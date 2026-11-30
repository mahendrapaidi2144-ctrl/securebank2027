#!/bin/bash
# ValidateService: wait up to ~4 minutes for the health endpoint. A failure here
# fails the deployment and CodeDeploy rolls back automatically.
for i in $(seq 1 48); do
  STATUS=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:8080/actuator/health || true)
  if [ "$STATUS" = "200" ]; then
    echo "Health check passed after $((i * 5)) seconds"
    exit 0
  fi
  echo "Waiting for the app (HTTP $STATUS)..."
  sleep 5
done
echo "Health check failed - last 50 lines of the Tomcat log:"
tail -n 50 /opt/tomcat/logs/catalina.out || true
exit 1
