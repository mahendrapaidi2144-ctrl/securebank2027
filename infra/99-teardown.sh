#!/bin/bash
# SecureBank teardown: deletes everything the runbook creates, in dependency order.
# Run from anywhere:  bash infra/99-teardown.sh          (keeps the CodeCommit repo + DB password)
#                     bash infra/99-teardown.sh --all    (also deletes the repo and the password)
REGION=${AWS_REGION:-ap-southeast-2}
P=${P:-securebank}
export AWS_DEFAULT_REGION=$REGION

read -p "Delete ALL SecureBank resources in $REGION? Type 'yes': " ANSWER
[ "$ANSWER" = "yes" ] || { echo "Cancelled."; exit 1; }

out() { aws cloudformation describe-stacks --stack-name "$1" \
  --query "Stacks[0].Outputs[?OutputKey=='$2'].OutputValue" --output text 2>/dev/null; }
del() { echo ">> deleting stack $1"; aws cloudformation delete-stack --stack-name "$1" 2>/dev/null
        aws cloudformation wait stack-delete-complete --stack-name "$1" 2>/dev/null; }

# 1. Kubernetes load balancer first (it lives in the VPC but isn't owned by CloudFormation)
if aws eks describe-cluster --name $P-eks >/dev/null 2>&1; then
  aws eks update-kubeconfig --name $P-eks >/dev/null
  kubectl -n securebank delete svc securebank --ignore-not-found --wait=true
fi

# 2. Optional demo + pipeline
del $P-peering
del $P-cicd

# 3. EKS cluster (removes its eksctl-* stacks)
if aws eks describe-cluster --name $P-eks >/dev/null 2>&1; then
  eksctl delete cluster --name $P-eks --region $REGION --wait
fi

# 4. Dev environment
del $P-dev

# 5. Empty the versioned artifact bucket, then the data stack
B=$(out $P-data ArtifactBucketName)
if [ -n "$B" ] && [ "$B" != "None" ]; then
  echo ">> emptying s3://$B"
  while :; do
    JSON=$(aws s3api list-object-versions --bucket "$B" --max-items 500 --output json 2>/dev/null \
      | jq '{Objects: ([.Versions[]?, .DeleteMarkers[]?] | map({Key, VersionId})), Quiet: true}')
    [ "$(echo "$JSON" | jq '.Objects | length')" -eq 0 ] && break
    aws s3api delete-objects --bucket "$B" --delete "$JSON" >/dev/null
  done
fi
del $P-data

# 6. Network last
del $P-network

# 7. Manual DR snapshots from Phase 8
for s in $(aws rds describe-db-snapshots --snapshot-type manual \
    --query "DBSnapshots[?starts_with(DBSnapshotIdentifier,'$P')].DBSnapshotIdentifier" --output text); do
  echo ">> deleting snapshot $s"; aws rds delete-db-snapshot --db-snapshot-identifier $s >/dev/null
done

if [ "$1" = "--all" ]; then
  aws ssm delete-parameter --name /$P/db/password 2>/dev/null && echo ">> deleted /$P/db/password"
  aws codecommit delete-repository --repository-name $P-app >/dev/null 2>&1 && echo ">> deleted CodeCommit repo"
fi

echo
echo "Remaining SecureBank stacks (should be empty):"
aws cloudformation list-stacks --stack-status-filter CREATE_COMPLETE UPDATE_COMPLETE ROLLBACK_COMPLETE DELETE_FAILED \
  --query "StackSummaries[?contains(StackName,'securebank')].[StackName,StackStatus]" --output table
echo "NAT gateways still running (should be none):"
aws ec2 describe-nat-gateways --filter Name=state,Values=available,pending \
  --query "NatGateways[].NatGatewayId" --output text
