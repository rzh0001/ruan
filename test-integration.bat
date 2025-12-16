@echo off
chcp 65001 > nul
echo ========================================
echo 前后端集成测试脚本
echo ========================================
echo.

echo [1/4] 检查Java环境...
java -version
if %errorlevel% neq 0 (
    echo 错误：Java环境未配置或版本不兼容
    pause
    exit /b 1
)
echo Java环境检查通过
echo.

echo [2/4] 检查Node.js环境...
node --version
if %errorlevel% neq 0 (
    echo 错误：Node.js环境未配置
    pause
    exit /b 1
)
echo Node.js环境检查通过
echo.

echo [3/4] 编译后端项目...
call mvn clean compile -DskipTests
if %errorlevel% neq 0 (
    echo 错误：后端项目编译失败
    pause
    exit /b 1
)
echo 后端项目编译成功
echo.

echo [4/4] 检查前端依赖...
cd ruan-web
if exist node_modules (
    echo 前端依赖已安装
) else (
    echo 正在安装前端依赖...
    call pnpm install
    if %errorlevel% neq 0 (
        echo 错误：前端依赖安装失败
        cd ..
        pause
        exit /b 1
    )
)
cd ..
echo.

echo ========================================
echo 集成测试完成！
echo ========================================
echo.
echo 启动说明：
echo 1. 启动后端：运行 start-backend.bat
echo 2. 启动前端：cd ruan-web && pnpm dev
echo 3. 访问地址：http://localhost:3000
echo.
echo 注意事项：
echo - 确保MySQL数据库已启动并配置正确
echo - 确保Redis服务已启动
echo - 后端默认端口：8080
echo - 前端默认端口：3000
echo.
pause