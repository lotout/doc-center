@echo off
rem ============================================================
rem  双击启动：Tomcat 9 + 已部署的 cms.war
rem  本机没有配置系统级 JAVA_HOME，PATH 里的 java 是 JDK 25，
rem  用 25 跑 JSP 会报 Unable to compile class for JSP，所以这里锁定 JDK 17。
rem ============================================================
set "JAVA_HOME=C://Program Files\Java\jdk-17"
set "CATALINA_HOME=E://apache-tomcat-9.0.85"
set "CATALINA_BASE=E://apache-tomcat-9.0.85"

if not exist "%JAVA_HOME%\bin\java.exe" (
    echo [错误] 找不到 JDK 17：%JAVA_HOME%
    pause
    exit /b 1
)
if not exist "%CATALINA_HOME%\bin\startup.bat" (
    echo [错误] 找不到 Tomcat：%CATALINA_HOME%
    pause
    exit /b 1
)

cd /d "%CATALINA_HOME%\bin"
call startup.bat

echo.
echo 正在启动 Tomcat（约 3 秒），随后自动打开浏览器...
echo 地址：     前台 http://localhost:8080/cms/    后台 http://localhost:8080/cms/admin/login
echo 测试账号： admin / editor / reader，口令均为 123456
timeout /t 4 >nul
start "" http://localhost:8080/cms/
echo.
echo 已发起启动。若页面 404，等 2 秒刷新一次；停服用 stop-server.cmd。
timeout /t 3 >nul
