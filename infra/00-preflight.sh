#!/bin/bash
# SecureBank pre-flight check. Creates nothing that it doesn't delete again.
# Run from the repo root:  bash infra/00-preflight.sh
# It tells you, before any stack runs, whether this account allows what the project needs.

REGION=${AWS_REGION:-ap-southeast-2}
P=${P:-securebank}
PASS=0; FAIL=0
ok()   { echo "  PASS  $1"; PASS=$((PASS+1)); }
bad()  { echo "  FAIL  $1"; echo "        -> $2"; FAIL=$((FAIL+1)); }
try()  { # try "<label>" <command...>
  local label=$1; shift
  local out; out=$("$@" 2>&1) && ok "$label" || bad "$label" "$(echo "$out" | tail -1 | cut -c1-220)"
}

echo "== Identity and Region"
ID=$(aws sts get-caller-identity --query Arn --output text 2>&1) && ok "Signed in as $ID" || bad "AWS credentials" "$ID"
[ "$REGION" = "ap-southeast-2" ] && ok "Region is ap-southeast-2" || bad "Region is $REGION" "export AWS_REGION=ap-southeast-2"

echo "== Instance types (Free plan)"
ELIGIBLE=$(aws ec2 describe-instance-types --region $REGION --filters Name=free-tier-eligible,Values=true \
  --query "InstanceTypes[*].InstanceType" --output text 2>/dev/null)
for t in t3.small c7i-flex.large; do
  echo "$ELIGIBLE" | grep -qw "$t" && ok "$t is free-tier eligible" || bad "$t not in the eligible list" "edit infra/03-dev.yaml or infra/04-eks-cluster.yaml"
done
AMI=$(aws ssm get-parameter --region $REGION --name /aws/service/ami-amazon-linux-latest/al2023-ami-kernel-default-x86_64 --query Parameter.Value --output text 2>/dev/null)
for t in t3.small c7i-flex.large; do
  OUT=$(aws ec2 run-instances --region $REGION --dry-run --image-id "$AMI" --instance-type $t --count 1 2>&1)
  echo "$OUT" | grep -q DryRunOperation && ok "EC2 launch allowed for $t (dry run)" || bad "EC2 launch $t" "$(echo "$OUT" | tail -1 | cut -c1-220)"
done

echo "== IAM role creation (CloudFormation and eksctl need this)"
TRUST='{"Version":"2012-10-17","Statement":[{"Effect":"Allow","Principal":{"Service":"ec2.amazonaws.com"},"Action":"sts:AssumeRole"}]}'
R=$P-preflight-role
cleanup() {
  aws iam remove-role-from-instance-profile --instance-profile-name $R --role-name $R >/dev/null 2>&1
  aws iam delete-instance-profile --instance-profile-name $R >/dev/null 2>&1
  aws iam delete-role-policy --role-name $R --policy-name test >/dev/null 2>&1
  aws iam detach-role-policy --role-name $R --policy-arn arn:aws:iam::aws:policy/AmazonSSMManagedInstanceCore >/dev/null 2>&1
  aws iam delete-role --role-name $R >/dev/null 2>&1
}
cleanup
try "iam:CreateRole"            aws iam create-role --role-name $R --assume-role-policy-document "$TRUST"
try "iam:AttachRolePolicy"      aws iam attach-role-policy --role-name $R --policy-arn arn:aws:iam::aws:policy/AmazonSSMManagedInstanceCore
try "iam:PutRolePolicy"         aws iam put-role-policy --role-name $R --policy-name test --policy-document '{"Version":"2012-10-17","Statement":[{"Effect":"Allow","Action":"s3:ListBucket","Resource":"*"}]}'
try "iam:CreateInstanceProfile" aws iam create-instance-profile --instance-profile-name $R
try "iam:AddRoleToInstanceProfile" aws iam add-role-to-instance-profile --instance-profile-name $R --role-name $R
cleanup

echo "== Services used by the project"
try "CloudFormation"  aws cloudformation list-stacks --region $REGION --max-items 1
try "CodeCommit"      aws codecommit list-repositories --region $REGION
try "CodeBuild"       aws codebuild list-projects --region $REGION
try "CodeDeploy"      aws deploy list-applications --region $REGION
try "CodePipeline"    aws codepipeline list-pipelines --region $REGION
try "ECR"             aws ecr describe-repositories --region $REGION
try "EKS"             aws eks list-clusters --region $REGION
try "SSM Parameter Store" aws ssm describe-parameters --region $REGION --max-items 1
try "SNS"             aws sns list-topics --region $REGION
try "ELB"             aws elbv2 describe-load-balancers --region $REGION
try "Auto Scaling"    aws autoscaling describe-auto-scaling-groups --region $REGION --max-items 1
OPT=$(aws rds describe-orderable-db-instance-options --region $REGION --engine mysql --engine-version 8.4 \
  --db-instance-class db.t3.micro --query "OrderableDBInstanceOptions[0].DBInstanceClass" --output text 2>&1)
[ "$OPT" = "db.t3.micro" ] && ok "RDS MySQL 8.4 on db.t3.micro is offered" || bad "RDS MySQL 8.4 / db.t3.micro" "$OPT"

echo
echo "== Result: $PASS passed, $FAIL failed"
[ $FAIL -eq 0 ] && echo "   Account is ready. Continue with Phase 1." || echo "   Fix or report the FAIL lines before creating any stack."
