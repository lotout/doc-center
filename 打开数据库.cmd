@echo off
rem ============================================================
rem  双击打开数据库（MySQL 命令行，直接进 ssm_file_db）
rem  常用命令：
rem    show tables;                        看有哪几张表
rem    desc file_info;                     看表结构
rem    select * from sys_user;             看账号（密码是摘要，不是明文）
rem    select id,origin_name,file_path,status,download_count from file_info;
rem    exit                                退出
rem  注意：每条 SQL 结尾必须带分号 ; 才会执行
rem ============================================================
set "MYSQL=C://Program Files\MySQL\MySQL Server 9.5\bin\mysql.exe"

if not exist "%MYSQL%" (
    echo [错误] 找不到 mysql.exe：%MYSQL%
    pause
    exit /b 1
)

echo 正在连接 ssm_file_db ...
echo 提示：每条 SQL 结尾要加分号 ;    退出用 exit
echo.
"%MYSQL%" -uroot -p20050930qq --default-character-set=utf8mb4 ssm_file_db

echo.
echo 已退出数据库。按任意键关闭窗口。
pause >nul
