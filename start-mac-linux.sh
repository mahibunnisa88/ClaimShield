#!/bin/sh
# Starts the website and API at http://localhost:8080
cd "$(dirname "$0")/backend" && mvn spring-boot:run
