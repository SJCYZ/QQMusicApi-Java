@echo off
REM Maven Wrapper (safe for CMD & PowerShell)
SETLOCAL EnableExtensions EnableDelayedExpansion

set "BASE_DIR=%~dp0"
REM strip trailing backslash
if "!BASE_DIR:~-1!"=="\" set "BASE_DIR=!BASE_DIR:~0,-1!"

set "WRAPPER_DIR=!BASE_DIR!\.mvn\wrapper"
set "JAR=!WRAPPER_DIR!\maven-wrapper.jar"
set "PROPS=!WRAPPER_DIR!\maven-wrapper.properties"

if "%JAVA_HOME%"=="" (set "JAVA_EXEC=java") else (set "JAVA_EXEC=%JAVA_HOME%\bin\java")

if not exist "!JAR!" (
  if not exist "!WRAPPER_DIR!" mkdir "!WRAPPER_DIR!"
  if not exist "!PROPS!" (
    echo Missing !PROPS!
    exit /b 1
  )
  set "WRAPPER_URL=https://repo.maven.apache.org/maven2/org/apache/maven/wrapper/maven-wrapper/3.2.0/maven-wrapper-3.2.0.jar"
  for /f "usebackq tokens=1,* delims==" %%A in (`findstr /b wrapperUrl= "!PROPS!"`) do set "WRAPPER_URL=%%B"
  if "!WRAPPER_URL!"=="" set "WRAPPER_URL=https://repo.maven.apache.org/maven2/org/apache/maven/wrapper/maven-wrapper/3.2.0/maven-wrapper-3.2.0.jar"
  echo Downloading Maven Wrapper jar from !WRAPPER_URL!
  powershell -NoProfile -Command "[Net.ServicePointManager]::SecurityProtocol=[Net.SecurityProtocolType]::Tls12; (New-Object Net.WebClient).DownloadFile('!WRAPPER_URL!','!JAR!')" || exit /b 1
)

"!JAVA_EXEC!" %MAVEN_OPTS% -classpath "!JAR!" -Dmaven.multiModuleProjectDirectory="!BASE_DIR!" org.apache.maven.wrapper.MavenWrapperMain %*
ENDLOCAL
