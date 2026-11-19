@echo off
rem
rem Gradle start up script for Windows
rem

setlocal

set "DIRNAME=%~dp0"
set "APP_HOME=%DIRNAME%."

set "CLASSPATH=%APP_HOME%gradle\wrapper\gradle-wrapper.jar"

if defined JAVA_HOME set JAVACMD=%JAVA_HOME%\bin\java
if not defined JAVACMD set JAVACMD=java

"%JAVACMD%" -classpath "%CLASSPATH%" org.gradle.wrapper.GradleWrapperMain %*
