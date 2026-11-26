@echo off
rem ============================================================
rem JavaEEwork 独立部署启动脚本（Windows / Tomcat 9）
rem 说明：不经过 IDE，直接用 Tomcat 9 的 catalina.bat 启动独立实例
rem ============================================================
setlocal

set "JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-8.0.504.1-hotspot"
set "CATALINA_HOME=D:\Tomcat\apache-tomcat-9.0.121"
set "CATALINA_BASE=D:\javaee-deploy\tomcat-base"

set "JAVA_OPTS=-Xms256m -Xmx512m -Dfile.encoding=UTF-8"
set "CATALINA_OPTS=-Djava.awt.headless=true"

echo [start] JAVA_HOME=%JAVA_HOME%
echo [start] CATALINA_HOME=%CATALINA_HOME%
echo [start] CATALINA_BASE=%CATALINA_BASE%
echo [start] HTTP port : 8080

call "%CATALINA_HOME%\bin\catalina.bat" run
