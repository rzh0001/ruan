@echo off
echo 执行权限系统数据库迁移脚本...
echo.
echo 请确保 MySQL 服务正在运行，并且数据库连接信息正确：
echo 主机: 127.0.0.1:3306
echo 数据库: ruan
echo 用户名: root
echo.
echo 如果您已安装 MySQL 客户端，请执行以下命令：
echo mysql -h 127.0.0.1 -P 3306 -u root -p ruan ^< V5__create_permission_system.sql
echo.
echo 或者：
echo 1. 使用 MySQL Workbench 或其他 GUI 工具
echo 2. 连接到数据库 ruan
echo 3. 打开并执行 V5__create_permission_system.sql 文件
echo.
pause