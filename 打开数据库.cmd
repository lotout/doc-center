@echo off
rem ============================================================
rem  双击打开数据库（MySQL 命令行，直接进 cms_db）
rem  常用命令：
rem    show tables;                              看有哪几张表
rem    select username,role,status from sys_user; 看账号与角色（密码是摘要，不是明文）
rem    select id,name,code,parent_id,status from cms_category;
rem    select id,title,status,publish_time from cms_article;
rem    select id,origin_name,article_id,file_size from file_info;
rem    exit                                       退出
rem  注意：每条 SQL 结尾必须带分号 ; 才会执行
rem ============================================================
set "MYSQL=C://Program Files\MySQL\MySQL Server 9.5\bin\mysql.exe"

if not exist "%MYSQL%" (
    echo [错误] 找不到 mysql.exe：%MYSQL%
    pause
    exit /b 1
)

echo 正在连接 cms_db ...
echo 提示：每条 SQL 结尾要加分号 ;    退出用 exit
echo.
"%MYSQL%" -uroot -p20050930qq --default-character-set=utf8mb4 cms_db

echo.
echo 已退出数据库。按任意键关闭窗口。
pause >nul
