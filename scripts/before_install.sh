#!/bin/bash
# BeforeInstall: clean the release folder so the new WAR is copied into an empty place
set -e
rm -rf /opt/securebank/release
mkdir -p /opt/securebank/release
