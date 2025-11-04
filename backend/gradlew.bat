@echo off
rem -----------------------------------------------------------------------------
rem Gradle wrapper batch script for Windows with auto-download of gradle-wrapper.jar
rem If the wrapper jar is missing, this script will attempt to download
rem https://repo1.maven.org/maven2/org/gradle/gradle-wrapper/8.6/gradle-wrapper-8.6.jar
rem Requires PowerShell to be available on PATH.
rem -----------------------------------------------------------------------------

if "%JAVA_HOME%"=="" (
  echo Warning: JAVA_HOME is not set. Make sure Java 21 is installed and JAVA_HOME points to it.
)

set DIRNAME=%~dp0

rem 如果仓库中存在明确的 jdk-21.0.8 目录，则强制使用它作为 JAVA_HOME（优先级最高）
if exist "%DIRNAME%jdk-21.0.8\bin\java.exe" (
  set "_OLD_JAVA_HOME=%JAVA_HOME%"
  set "JAVA_HOME=%DIRNAME%jdk-21.0.8"
)

rem 优先使用仓库内解压的本地 Gradle 分发（如 gradle-8.6）
if exist "%DIRNAME%gradle-8.6\bin\gradle.bat" (
  rem 如果项目内包含 jdk21，优先用该 JDK 运行本地 gradle
  rem 查找任意 jdk* 目录（例如 jdk21, jdk-21.08），优先使用第一个包含 java.exe 的
  set "FOUND_JDK="
  for /d %%G in ("%DIRNAME%jdk*") do (
    if exist "%%~G\bin\java.exe" (
      set "FOUND_JDK=%%~G"
      goto :FOUNDJDK
    )
  )
  :FOUNDJDK
  if defined FOUND_JDK (
    set "_OLD_JAVA_HOME=%JAVA_HOME%"
    set "JAVA_HOME=%FOUND_JDK%"
    "%DIRNAME%gradle-8.6\bin\gradle.bat" %*
    set "JAVA_HOME=%_OLD_JAVA_HOME%"
    exit /b %ERRORLEVEL%
  ) else (
    rem 调用本地 gradle 分发
    "%DIRNAME%gradle-8.6\bin\gradle.bat" %*
    exit /b %ERRORLEVEL%
  )
)

set CLASSPATH=%DIRNAME%gradle\wrapper\gradle-wrapper.jar

rem Accept an existing gradle-wrapper-<version>.jar if present
if not exist "%CLASSPATH%" (
  if exist "%DIRNAME%gradle\wrapper\gradle-wrapper-8.6.jar" (
    set CLASSPATH=%DIRNAME%gradle\wrapper\gradle-wrapper-8.6.jar
  )
)

if not exist "%CLASSPATH%" (
  echo gradle-wrapper.jar not found. Attempting to download gradle-wrapper-8.6.jar from Maven Central...
  if exist "%SystemRoot%\System32\WindowsPowerShell\v1.0\powershell.exe" (
    powershell -Command "try { (New-Object System.Net.WebClient).DownloadFile('https://repo1.maven.org/maven2/org/gradle/gradle-wrapper/8.6/gradle-wrapper-8.6.jar','%CLASSPATH%') } catch { exit 1 }"
    if not exist "%CLASSPATH%" (
      echo Failed to download gradle-wrapper.jar; please add gradle\wrapper\gradle-wrapper.jar manually.
      exit /b 1
    )
  ) else (
    echo PowerShell not found; cannot download gradle-wrapper.jar. Please add gradle\wrapper\gradle-wrapper.jar manually.
    exit /b 1
  )
)

java -jar "%CLASSPATH%" %*
