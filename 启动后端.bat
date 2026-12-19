@echo off
title 考研学习系统后端（关闭此窗口即停止系统）
set "MVN=E:\Program Files\JetBrains\IntelliJ IDEA 2025.3.3\plugins\maven\lib\maven3\bin\mvn.cmd"
if not exist "%MVN%" set "MVN=mvn"
cd /d "%~dp0backend"
copy /Y "..\frontend\index.html" "src\main\resources\static\index.html" >nul 2>&1
copy /Y "..\frontend\seed-data.js" "src\main\resources\static\seed-data.js" >nul 2>&1
copy /Y "..\frontend\english-data.js" "src\main\resources\static\english-data.js" >nul 2>&1
set "KEYFILE=%USERPROFILE%\.workbuddy\kaoyan_ai_key.txt"
if exist "%KEYFILE%" set /p AI_API_KEY=<"%KEYFILE%"
if defined AI_API_KEY (echo AI Key: 已加载（服务端环境变量）) else (echo AI Key: 未配置，AI 助手不可用但其它功能正常)
echo 后端服务启动中，端口 8080...
"%MVN%" -B -f "pom.xml" -DskipTests spring-boot:run "-Dspring-boot.run.arguments=--server.port=8080"
