#!/bin/bash
# ApplicationStart: start Tomcat
set -e
systemctl start tomcat
echo "Tomcat started"
