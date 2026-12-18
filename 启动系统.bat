@echo off
chcp 65001 >nul
title 考研学习系统 - 启动器
cd /d "%~dp0"

echo ============================================
echo    AI 考研学习管理系统  一键启动
echo    22408 · 数学二 / 英语二 / 政治 / 408
echo ============================================
echo.

set "BACKEND=%~dp0backend"
set "MVN=E:\Program Files\JetBrains\IntelliJ IDEA 2025.3.3\plugins\maven\lib\maven3\bin\mvn.cmd"
set "JAVA_OK="

where java >nul 2>&1 && set JAVA_OK=1
if not defined JAVA_OK (
  echo [错误] 未找到 Java。请确认已安装 JDK 17 并在 PATH 中。
  pause
  exit /b 1
)

if not exist "%MVN%" (
  echo [提示] 未找到 IDEA 自带 Maven，尝试从 PATH 查找...
  set "MVN=mvn"
)

echo [1/3] 正在编译后端（首次约需 1 分钟）...
call "%MVN%" -B -q -f "%BACKEND%\pom.xml" -DskipTests package
if errorlevel 1 (
  echo [错误] 编译失败，请把上面的红色报错发给小助。
  pause
  exit /b 1
)

echo [2/3] 编译完成，正在启动服务（端口 8080）...
start "考研学习系统后端" cmd /c ""%MVN%" -B -q -f "%BACKEND%\pom.xml" -DskipTests spring-boot:run "-Dspring-boot.run.arguments=--server.port=8080""

echo [3/3] 等待服务就绪并打开浏览器...
powershell -NoProfile -Command "$ok=$false; for($i=0;$i -lt 40;$i++){ try{ $r=Invoke-WebRequest -Uri 'http://127.0.0.1:8080/api/meta/subjects' -TimeoutSec 2 -UseBasicParsing; if($r.StatusCode -eq 200){$ok=$true;break} }catch{}; Start-Sleep -Milliseconds 700 }; if($ok){ Start-Process 'http://127.0.0.1:8080' } else { Write-Host '[提示] 服务启动较慢，请稍后手动打开 http://127.0.0.1:8080' }"

echo.
echo 系统已启动，浏览器应已自动打开。
echo 使用说明：
echo   - 网址：http://127.0.0.1:8080
echo   - 数据存在 backend\data 下，关掉网页/重启都不丢
echo   - 要停止系统：关闭那个标题为「考研学习系统后端」的黑色窗口
echo   - AI 助手需在服务端配置 API Key（见 README），不配不影响其它功能
echo.
pause
