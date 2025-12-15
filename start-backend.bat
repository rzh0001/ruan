@echo off
echo 启动 Ruan 后端应用...
echo.
echo 应用将在以下地址启动：
echo - 主应用: http://localhost:8080
echo - Swagger UI: http://localhost:8080/swagger-ui.html
echo - API 文档: http://localhost:8080/v3/api-docs
echo.
echo 按 Ctrl+C 停止应用
echo.

java -jar ruan-starter/target/ruan-starter-1.0.jar --spring.profiles.active=dev

pause