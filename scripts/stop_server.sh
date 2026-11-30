#!/bin/bash
# ApplicationStop: stop Tomcat if it is running (runs the PREVIOUS revision's copy of this script)
set -e
if systemctl is-active --quiet tomcat; then
  systemctl stop tomcat
  echo "Tomcat stopped"
else
  echo "Tomcat was not running"
fi
