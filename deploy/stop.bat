@echo off
rem ============================================================
rem JavaEEwork 独立部署停止脚本（Windows / Tomcat 9）
rem ============================================================
setlocal

set "JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-8.0.504.1-hotspot"
set "CATALINA_HOME=D:\Tomcat\apache-tomcat-9.0.121"
set "CATALINA_BASE=D:\javaee-deploy\tomcat-base"

call "%CATALINA_HOME%\bin\catalina.bat" stop
