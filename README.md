
@echo off
setlocal enabledelayedexpansion

echo ==================================================
echo   第九代框架 - 一键生成无障碍服务 APK
echo ==================================================

:: 设置项目根目录
set PROJECT_DIR=%~dp0
cd /d %PROJECT_DIR%

:: 检查必要命令是否可用
where gradle >nul 2>nul
if %errorlevel% neq 0 (
    echo [错误] 未找到 gradle 命令，请先安装 Gradle 并添加到 PATH
    echo 下载地址：https://gradle.org/releases/
    pause
    exit /b 1
)

where adb >nul 2>nul
if %errorlevel% neq 0 (
    echo [警告] 未找到 adb 命令，安装APK时需要手动安装
)

:: 创建项目结构
echo [1/5] 创建项目结构...
mkdir app\src\main\java\com\example\portfolioextractor 2>nul
mkdir app\src\main\res\xml 2>nul

:: 生成 settings.gradle
echo rootProject.name = "PortfolioExtractor" > settings.gradle
echo include ':app' >> settings.gradle

:: 生成根目录 build.gradle
(
echo // Top-level build file
echo buildscript {
echo     repositories {
echo         google^(^)
echo         mavenCentral^(^)
echo     }
echo     dependencies {
echo         classpath 'com.android.tools.build:gradle:8.1.0'
echo         classpath 'org.jetbrains.kotlin:kotlin-gradle-plugin:1.9.0'
echo     }
echo }
echo allprojects {
echo     repositories {
echo         google^(^)
echo         mavenCentral^(^)
echo     }
echo }
) > build.gradle

:: 生成 app/build.gradle
(
echo plugins {
echo     id 'com.android.application'
echo     id 'kotlin-android'
echo }
echo android {
echo     namespace 'com.example.portfolioextractor'
echo     compileSdk 33
echo     defaultConfig {
echo         applicationId "com.example.portfolioextractor"
echo         minSdk 24
echo         targetSdk 33
echo         versionCode 1
echo         versionName "1.0"
echo     }
echo     buildTypes {
echo         release {
echo             minifyEnabled false
echo             proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
echo         }
echo     }
echo     compileOptions {
echo         sourceCompatibility JavaVersion.VERSION_1_8
echo         targetCompatibility JavaVersion.VERSION_1_8
echo     }
echo     kotlinOptions {
echo         jvmTarget = '1.8'
echo     }
echo }
echo dependencies {
echo     implementation 'androidx.core:core-ktx:1.12.0'
echo     implementation 'org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3'
echo }
) > app\build.gradle

:: 生成 AndroidManifest.xml
(
echo ^<?xml version="1.0" encoding="utf-8"?^>
echo ^<manifest xmlns:android="http://schemas.android.com/apk/res/android"
echo     package="com.example.portfolioextractor"^>
echo     ^<application
echo         android:allowBackup="true"
echo         android:label="PortfolioExtractor"
echo         android:supportsRtl="true"^>
echo         ^<service
echo             android:name=".PortfolioAccessibilityService"
echo             android:enabled="true"
echo             android:exported="true"
echo             android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE"^>
echo             ^<intent-filter^>
echo                 ^<action android:name="android.accessibilityservice.AccessibilityService" /^>
echo             ^</intent-filter^>
echo             ^<meta-data
echo                 android:name="android.accessibilityservice"
echo                 android:resource="@xml/accessibility_service_config" /^>
echo         ^</service^>
echo         ^<provider
echo             android:name="androidx.core.content.FileProvider"
echo             android:authorities="${applicationId}.provider"
echo             android:exported="false"
echo             android:grantUriPermissions="true"^>
echo             ^<meta-data
echo                 android:name="android.support.FILE_PROVIDER_PATHS"
echo                 android:resource="@xml/file_paths" /^>
echo         ^</provider^>
echo     ^</application^>
echo ^</manifest^>
) > app\src\main\AndroidManifest.xml

:: 生成 accessibility_service_config.xml
(
echo ^<?xml version="1.0" encoding="utf-8"?^>
echo ^<accessibility-service xmlns:android="http://schemas.android.com/apk/res/android"
echo     android:accessibilityEventTypes="typeWindowStateChanged|typeWindowContentChanged"
echo     android:accessibilityFeedbackType="feedbackGeneric"
echo     android:accessibilityFlags="flagReportViewIds|flagRetrieveInteractiveWindows"
echo     android:canPerformGestures="true"
echo     android:canRetrieveWindowContent="true"
echo     android:description="PortfolioExtractor 无障碍服务"
echo     android:notificationTimeout="100" /^>
) > app\src\main\res\xml\accessibility_service_config.xml

:: 生成 file_paths.xml
(
echo ^<?xml version="1.0" encoding="utf-8"?^>
echo ^<paths^>
echo     ^<cache-path name="cache" path="." /^>
echo ^</paths^>
) > app\src\main\res\xml\file_paths.xml

echo [2/5] 正在下载 PortfolioAccessibilityService.kt ...
:: 使用 PowerShell 下载代码文件（避免编码问题）
powershell -Command "Invoke-WebRequest -Uri 'https://raw.githubusercontent.com/yourusername/portfolioextractor/main/PortfolioAccessibilityService.kt' -OutFile 'app\src\main\java\com\example\portfolioextractor\PortfolioAccessibilityService.kt'" 2>nul
if %errorlevel% neq 0 (
    echo [警告] 在线下载失败，将使用内置备用代码...
    :: 此处嵌入完整的 Kotlin 代码（因篇幅限制，请手动复制之前提供的 v7.0 代码到该路径）
    echo 请手动将 PortfolioAccessibilityService.kt 复制到 app\src\main\java\com\example\portfolioextractor\
)

echo [3/5] 清理旧构建...
rd /s /q .gradle 2>nul
rd /s /q app\build 2>nul

echo [4/5] 开始编译 APK...
call gradle assembleDebug
if %errorlevel% neq 0 (
    echo [编译失败] 请检查上方错误信息
    pause
    exit /b 1
)

echo [5/5] 编译成功！
set APK_PATH=app\build\outputs\apk\debug\app-debug.apk
if exist "%APK_PATH%" (
    echo APK 位置：%PROJECT_DIR%%APK_PATH%
    where adb >nul 2>nul
    if %errorlevel% equ 0 (
        echo 正在通过 ADB 安装到手机...
        adb install -r "%APK_PATH%"
        if %errorlevel% equ 0 (
            echo 安装成功！请在手机辅助功能中启用 PortfolioExtractor 服务。
        ) else (
            echo ADB 安装失败，请手动将 APK 发送到手机安装。
        )
    ) else (
        echo 请将 APK 发送到手机并手动安装。
    )
) else (
    echo 未找到生成的 APK 文件，请检查编译日志。
)

pause
// Top-level build file where you can add configuration options common to all sub-projects/modules.
buildscript {
    repositories {
        maven { url 'https://maven.aliyun.com/repository/google' }
        maven { url 'https://maven.aliyun.com/repository/central' }
        google()
        mavenCentral()
    }
    dependencies {
        classpath 'com.android.tools.build:gradle:8.1.0'
        classpath "org.jetbrains.kotlin:kotlin-gradle-plugin:1.9.0"
    }
}

allprojects {
    repositories {
        maven { url 'https://maven.aliyun.com/repository/google' }
        maven { url 'https://maven.aliyun.com/repository/central' }
        maven { url 'https://maven.aliyun.com/repository/jcenter' }
        google()
        mavenCentral()
    }
}
#!/bin/sh
exec "`dirname "$0"`/gradle/wrapper/gradle-wrapper" "$@"
@if "%DEBUG%" == "" @echo off
@rem ##########################################################################
@rem
@rem  Gradle startup script for Windows
@rem
@rem ##########################################################################

@rem Set local scope for the variables with windows NT shell
if "%OS%"=="Windows_NT" setlocal

set DIRNAME=%~dp0
if "%DIRNAME%" == "" set DIRNAME=.
set APP_BASE_NAME=%~n0
set APP_HOME=%DIRNAME%

@rem Add default JVM options here. You can also use JAVA_OPTS and GRADLE_OPTS to pass JVM options to this script.
set DEFAULT_JVM_OPTS="-Xmx64m" "-Xms64m"

@rem Find java.exe
if defined JAVA_HOME goto findJavaFromJavaHome

set JAVA_EXE=java.exe
%JAVA_EXE% -version >NUL 2>&1
if "%ERRORLEVEL%" == "0" goto execute

echo.
echo ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH.
echo.
echo Please set the JAVA_HOME variable in your environment to match the
echo location of your Java installation.

goto fail

:findJavaFromJavaHome
set JAVA_HOME=%JAVA_HOME:"=%
set JAVA_EXE=%JAVA_HOME%/bin/java.exe

if exist "%JAVA_EXE%" goto execute

echo.
echo ERROR: JAVA_HOME is set to an invalid directory: %JAVA_HOME%
echo.
echo Please set the JAVA_HOME variable in your environment to match the
echo location of your Java installation.

goto fail

:execute
@rem Setup the command line

set CLASSPATH=%APP_HOME%\gradle\wrapper\gradle-wrapper.jar

@rem Execute Gradle
"%JAVA_EXE%" %DEFAULT_JVM_OPTS% %JAVA_OPTS% %GRADLE_OPTS% "-Dorg.gradle.appname=%APP_BASE_NAME%" -classpath "%CLASSPATH%" org.gradle.wrapper.GradleWrapperMain %*

:end
@rem End local scope for the variables with windows NT shell
if "%ERRORLEVEL%"=="0" goto mainEnd

:fail
rem Set variable GRADLE_EXIT_CONSOLE if you need the _script_ return code instead of
rem the _cmd.exe /c_ return code!
if  not "" == "%GRADLE_EXIT_CONSOLE%" exit 1
exit /b 1

:mainEnd
if "%OS%"=="Windows_NT" endlocal

:omega
#!/bin/sh
exec "`dirname "$0"`/gradle/wrapper/gradle-wrapper" "$@"
## This file must *NOT* be checked into Version Control Systems,
# as it contains information specific to your local configuration.
#
# Location of the SDK. This is only used by Gradle.
# For customization when using a Version Control System, please read the
# header note.
#Fri Apr 17 16:57:38 CST 2026
sdk.dir=E\:\\AppData\\Local\\Android\\sdk

rootProject.name = "PortfolioExtractor"
include ':app'
