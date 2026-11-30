@echo off
rem 停服：同样需要锁定 JDK 17（本机没有系统级 JAVA_HOME）
set "JAVA_HOME=C://Program Files\Java\jdk-17"
set "CATALINA_HOME=E://apache-tomcat-9.0.85"
set "CATALINA_BASE=E://apache-tomcat-9.0.85"

cd /d "%CATALINA_HOME%\bin"
call shutdown.bat
echo.
echo 已发送停止指令。
timeout /t 2 >nul
