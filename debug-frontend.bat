@echo off
chcp 65001 > nul
echo ========================================
echo 前端启动调试脚本
echo ========================================
echo.

echo [1/5] 检查Node.js环境...
node --version
if %errorlevel% neq 0 (
    echo 错误：Node.js环境未配置
    pause
    exit /b 1
)
echo.

echo [2/5] 检查pnpm环境...
pnpm --version
if %errorlevel% neq 0 (
    echo 错误：pnpm未安装
    echo 安装命令：npm install -g pnpm
    pause
    exit /b 1
)
echo.

echo [3/5] 进入前端目录...
cd ruan-web
if %errorlevel% neq 0 (
    echo 错误：无法进入ruan-web目录
    pause
    exit /b 1
)
echo.

echo [4/5] 检查package.json...
if not exist package.json (
    echo 错误：package.json文件不存在
    cd ..
    pause
    exit /b 1
)
echo package.json存在
echo.

echo [5/5] 尝试启动前端...
echo 正在启动前端开发服务器...
echo 如果出现错误，请查看详细错误信息
echo.
pnpm dev
echo.

echo 如果启动失败，请检查以下几点：
echo 1. 确保所有依赖已安装：pnpm install
echo 2. 检查端口3006是否被占用
echo 3. 查看上方的详细错误信息
echo 4. 确保TypeScript配置正确
echo.
cd ..
pause