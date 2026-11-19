@echo off
setlocal
set "DIRNAME=%~dp0"
set "CLASSPATH=%DIRNAME%gradle\wrapper\gradle-wrapper.jar"
if defined JAVA_HOME set JAVACMD=%JAVA_HOME%\bin\java
if not defined JAVACMD set JAVACMD=java
"%JAVACMD%" -classpath "%CLASSPATH%" org.gradle.wrapper.GradleWrapperMain %*
