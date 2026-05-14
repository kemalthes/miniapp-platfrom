#!/bin/bash

echo "Starting Spring Boot..."
java org.springframework.boot.loader.launch.JarLauncher &

sleep 5

echo "Starting Nginx..."
nginx -g 'daemon off;'