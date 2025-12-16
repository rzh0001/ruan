@echo off
chcp 65001 > nul
echo ========================================
echo 快速启动前端
echo ========================================
echo.

echo 正在进入前端目录...
cd ruan-web

echo 正在启动前端开发服务器...
echo 端口：3006
echo 如果出现错误，请查看错误信息并反馈
echo.

pnpm dev

pause