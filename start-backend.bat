@echo off
echo 启动 Ruan 后端应用...
echo.

java -jar ruan-starter/target/ruan-starter-1.0.jar --spring.profiles.active=dev

pause