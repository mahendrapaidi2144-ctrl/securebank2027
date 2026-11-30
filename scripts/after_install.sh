#!/bin/bash
# AfterInstall: read DB settings from SSM Parameter Store, write Tomcat's setenv.sh,
# and install the WAR as the ROOT application.
set -euo pipefail

PREFIX=/securebank/db
TOKEN=$(curl -s -X PUT http://169.254.169.254/latest/api/token -H "X-aws-ec2-metadata-token-ttl-seconds: 60")
REGION=$(curl -s -H "X-aws-ec2-metadata-token: $TOKEN" http://169.254.169.254/latest/meta-data/placement/region)

param() {
  aws ssm get-parameter --region "$REGION" --name "$PREFIX/$1" --with-decryption \
    --query Parameter.Value --output text
}

DB_HOST=$(param host)
DB_NAME=$(param name)
DB_USERNAME=$(param username)
DB_PASSWORD=$(param password)

# setenv.sh is read by Tomcat at startup; readable only by the tomcat user
cat > /opt/tomcat/bin/setenv.sh <<ENV
export SPRING_PROFILES_ACTIVE=aws
export APP_ENV=dev
export BUILD_TAG='${DEPLOYMENT_ID:-}'
export DB_HOST='${DB_HOST}'
export DB_NAME='${DB_NAME}'
export DB_USERNAME='${DB_USERNAME}'
export DB_PASSWORD='${DB_PASSWORD}'
export CATALINA_OPTS="-Xms256m -Xmx512m"
ENV
chown tomcat:tomcat /opt/tomcat/bin/setenv.sh
chmod 600 /opt/tomcat/bin/setenv.sh

# Deploy as ROOT so the app answers on /
rm -rf /opt/tomcat/webapps/ROOT /opt/tomcat/webapps/ROOT.war
cp /opt/securebank/release/banking-app.war /opt/tomcat/webapps/ROOT.war
chown tomcat:tomcat /opt/tomcat/webapps/ROOT.war
echo "Installed WAR and wrote setenv.sh (DB host: $DB_HOST)"
