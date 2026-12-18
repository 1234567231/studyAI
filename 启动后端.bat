@echo off
title 考研学习系统后端（关闭此窗口即停止系统）
set "MVN=E:\Program Files\JetBrains\IntelliJ IDEA 2025.3.3\plugins\maven\lib\maven3\bin\mvn.cmd"
if not exist "%MVN%" set "MVN=mvn"
cd /d "%~dp0backend"
echo 后端服务启动中，端口 8080...
"%MVN%" -B -f "pom.xml" -DskipTests spring-boot:run "-Dspring-boot.run.arguments=--server.port=8080"
