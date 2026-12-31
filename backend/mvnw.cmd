@REM ----------------------------------------------------------------------------
@REM Maven Wrapper Script for Windows using bundled / downloaded Maven 3.9.9
@REM ----------------------------------------------------------------------------
@IF "%DEBUG%" == "" @ECHO OFF
@SETLOCAL EnableExtensions EnableDelayedExpansion

SET "DIRNAME=%~dp0"
IF "%DIRNAME%" == "" SET "DIRNAME=."
IF "%DIRNAME:~-1%" == "\" SET "DIRNAME=%DIRNAME:~0,-1%"

SET "MVN_EXE=%DIRNAME%\.mvn\apache-maven-3.9.9\bin\mvn.cmd"

IF NOT EXIST "%MVN_EXE%" (
    ECHO Initializing local Maven 3.9.9 distribution...
    powershell -ExecutionPolicy Bypass -File "%DIRNAME%\..\scripts\download-maven.ps1"
)

IF NOT DEFINED JAVA_HOME (
    IF EXIST "C:\Program Files\Microsoft\jdk-21.0.12.8-hotspot" (
        SET "JAVA_HOME=C:\Program Files\Microsoft\jdk-21.0.12.8-hotspot"
    )
)

CALL "%MVN_EXE%" -f "%DIRNAME%\pom.xml" %*
IF ERRORLEVEL 1 EXIT /B %ERRORLEVEL%
