@echo off
chcp 65001 > nul
echo ========================================
echo 前端启动测试脚本
echo ========================================
echo.

echo [1/3] 检查Node.js环境...
node --version
if %errorlevel% neq 0 (
    echo 错误：Node.js环境未配置
    pause
    exit /b 1
)
echo Node.js环境检查通过
echo.

echo [2/3] 检查pnpm环境...
pnpm --version
if %errorlevel% neq 0 (
    echo 错误：pnpm未安装，请先安装pnpm
    echo 安装命令：npm install -g pnpm
    pause
    exit /b 1
)
echo pnpm环境检查通过
echo.

echo [3/3] 进入前端目录并检查依赖...
cd ruan-web
if not exist node_modules (
    echo 正在安装前端依赖...
    call pnpm install
    if %errorlevel% neq 0 (
        echo 错误：前端依赖安装失败
        cd ..
        pause
        exit /b 1
    )
    echo 前端依赖安装成功
) else (
    echo 前端依赖已存在
)
echo.

echo ========================================
echo 前端环境检查完成！
echo ========================================
echo.
echo 启动前端开发服务器：
echo cd ruan-web
echo pnpm dev
echo.
echo 访问地址：http://localhost:3000
echo.
cd ..
pause