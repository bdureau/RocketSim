@echo off
setlocal EnableExtensions EnableDelayedExpansion
rem ===========================================================================
rem  build-exe.bat - Cree RocketSim.exe (Windows) avec jpackage (JDK 17+)
rem
rem  Usage :
rem     build-exe.bat              -> dist\RocketSim\RocketSim.exe  (dossier portable, aucun prerequis)
rem     build-exe.bat installer    -> dist\RocketSim-1.0.0.exe      (installeur, necessite WiX Toolset)
rem     build-exe.bat skiptests    -> comme le premier, sans lancer les tests Maven
rem
rem  Deux facons de compiler (detection automatique) :
rem   A) Variable JAVAFX_JMODS definie (recommande, ne requiert PAS Maven) :
rem        set JAVAFX_JMODS=C:\javafx-jmods-21.0.5
rem      (telecharger "JavaFX Windows jmods" sur https://gluonhq.com/products/javafx/)
rem      JavaFX est alors integre proprement au runtime Java embarque.
rem   B) Sinon Maven (mvn dans le PATH) : utilise le jar autonome rocketsim-desktop.jar.
rem
rem  Le resultat embarque son propre Java : l'utilisateur final n'installe rien.
rem ===========================================================================

set APP_NAME=RocketSim
set APP_VERSION=1.0.0
set VENDOR=RocketSim
set MAIN_CLASS=fr.rocketsim.desktop.Launcher
set CLI_CLASS=fr.rocketsim.core.cli.Main
set UPGRADE_UUID=6f1c2b7e-3d4a-4c8e-9a51-7b2e0f4d9c11

cd /d "%~dp0"
set ROOT=%CD%
set DIST=%ROOT%\dist
set WORK=%ROOT%\dist\_work
set INPUT=%WORK%\input

set PKG_TYPE=app-image
set SKIP_TESTS=
for %%A in (%*) do (
    if /I "%%A"=="installer" set PKG_TYPE=exe
    if /I "%%A"=="skiptests" set SKIP_TESTS=-DskipTests
)

echo.
echo ==== RocketSim : creation de l'executable Windows ====
echo.

rem ---------------------------------------------------------------- 1. JDK
where jpackage >nul 2>nul
if errorlevel 1 (
    if defined JAVA_HOME if exist "%JAVA_HOME%\bin\jpackage.exe" set "PATH=%JAVA_HOME%\bin;%PATH%"
)
where jpackage >nul 2>nul
if errorlevel 1 goto :err_jdk
for /f "tokens=*" %%V in ('jpackage --version 2^>nul') do set JPKG_VER=%%V
echo [OK] jpackage version !JPKG_VER!
for /f "tokens=1 delims=." %%M in ("!JPKG_VER!") do set JDK_MAJOR=%%M
if !JDK_MAJOR! LSS 17 goto :err_jdk

rem ---------------------------------------------------------------- 2. Nettoyage
if exist "%DIST%\%APP_NAME%" rmdir /s /q "%DIST%\%APP_NAME%"
if exist "%WORK%" rmdir /s /q "%WORK%"
mkdir "%INPUT%" || goto :err_generic

rem Modules Java necessaires au runtime embarque
rem  jdk.crypto.ec  : TLS vers thrustcurve.org (fusionne dans java.base a partir du JDK 22)
rem  jdk.localedata : formats francais (virgule decimale)
set JMODS=java.base,java.desktop,java.xml,java.logging,java.naming,java.net.http,jdk.unsupported,jdk.localedata,jdk.charsets
java --list-modules 2>nul | findstr /B /C:"jdk.crypto.ec" >nul && set JMODS=!JMODS!,jdk.crypto.ec

if defined JAVAFX_JMODS goto :build_jmods
where mvn >nul 2>nul
if errorlevel 1 goto :err_nobuild
goto :build_maven

rem ---------------------------------------------------------------- 3A. javac + jmods JavaFX
:build_jmods
if not exist "%JAVAFX_JMODS%\javafx.controls.jmod" goto :err_jmods
echo [..] Compilation javac avec JavaFX jmods : %JAVAFX_JMODS%
set CLASSES=%WORK%\classes
mkdir "%CLASSES%"
rem Fichier d'arguments javac : chemins entre guillemets, separateurs "/" (espaces dans le chemin acceptes)
(
    for /r "%ROOT%\rocket-core\src\main\java" %%F in (*.java) do (set "P=%%~fF" & echo "!P:\=/!")
    for /r "%ROOT%\rocket-desktop\src\main\java" %%F in (*.java) do (set "P=%%~fF" & echo "!P:\=/!")
) > "%WORK%\sources.txt"
javac -encoding UTF-8 --release 17 --module-path "%JAVAFX_JMODS%" --add-modules javafx.controls -d "%CLASSES%" @"%WORK%\sources.txt"
if errorlevel 1 goto :err_compile
xcopy /e /i /q /y "%ROOT%\rocket-desktop\src\main\resources" "%CLASSES%" >nul
jar --create --file "%INPUT%\rocketsim.jar" --main-class %MAIN_CLASS% -C "%CLASSES%" .
if errorlevel 1 goto :err_compile
set MAIN_JAR=rocketsim.jar
set JP_MODULES=--module-path "%JAVAFX_JMODS%" --add-modules !JMODS!,javafx.controls,javafx.graphics,javafx.base
goto :package

rem ---------------------------------------------------------------- 3B. Maven (jar autonome)
:build_maven
echo [..] Compilation Maven (mvn package %SKIP_TESTS%)
call mvn -q -B %SKIP_TESTS% package
if errorlevel 1 goto :err_compile
if not exist "%ROOT%\rocket-desktop\target\rocketsim-desktop.jar" goto :err_compile
copy /y "%ROOT%\rocket-desktop\target\rocketsim-desktop.jar" "%INPUT%\rocketsim.jar" >nul
set MAIN_JAR=rocketsim.jar
set JP_MODULES=--add-modules !JMODS!
goto :package

rem ---------------------------------------------------------------- 4. jpackage
:package
rem Lanceur console supplementaire : RocketSim-CLI.exe (ligne de commande)
(
    echo main-class=%CLI_CLASS%
    echo win-console=true
) > "%WORK%\cli.properties"

set ICON_OPT=
if exist "%ROOT%\packaging\rocketsim.ico" set ICON_OPT=--icon "%ROOT%\packaging\rocketsim.ico"

set TYPE_OPTS=
if /I "%PKG_TYPE%"=="exe" (
    call :check_wix || goto :err_wix
    set TYPE_OPTS=--win-menu --win-menu-group "RocketSim" --win-shortcut --win-dir-chooser --win-per-user-install --win-upgrade-uuid %UPGRADE_UUID%
)

echo [..] jpackage --type %PKG_TYPE%  (modules : !JMODS!)
jpackage --type %PKG_TYPE% ^
    --name %APP_NAME% ^
    --app-version %APP_VERSION% ^
    --vendor "%VENDOR%" ^
    --description "Simulateur 6-DDL TVC et gouvernes actives" ^
    --input "%INPUT%" ^
    --main-jar %MAIN_JAR% ^
    --main-class %MAIN_CLASS% ^
    !JP_MODULES! ^
    --add-launcher %APP_NAME%-CLI="%WORK%\cli.properties" ^
    --java-options "-Dfile.encoding=UTF-8" ^
    --java-options "-Xmx1g" ^
    --jlink-options "--strip-debug --no-man-pages --no-header-files --strip-native-commands" ^
    %ICON_OPT% ^
    !TYPE_OPTS! ^
    --dest "%DIST%"
if errorlevel 1 goto :err_package

rem Exemples livres a cote de l'application portable
if /I "%PKG_TYPE%"=="app-image" (
    xcopy /e /i /q /y "%ROOT%\examples" "%DIST%\%APP_NAME%\examples" >nul
)
rmdir /s /q "%WORK%" 2>nul

echo.
echo ==== Termine ====
if /I "%PKG_TYPE%"=="exe" (
    echo Installeur : %DIST%\%APP_NAME%-%APP_VERSION%.exe
) else (
    echo Application : %DIST%\%APP_NAME%\%APP_NAME%.exe
    echo Console     : %DIST%\%APP_NAME%\%APP_NAME%-CLI.exe --help
    echo Le dossier %DIST%\%APP_NAME% est portable : zippez-le et copiez-le sur n'importe quel PC Windows 64 bits.
)
echo.
endlocal
exit /b 0

rem ---------------------------------------------------------------- utilitaires
:check_wix
rem JDK 17-23 : WiX 3 (candle.exe / light.exe) ; JDK 24+ : WiX 4/5 (wix.exe) ou WiX 3
where candle >nul 2>nul && exit /b 0
where wix >nul 2>nul && exit /b 0
if exist "%WIX%bin\candle.exe" ( set "PATH=%WIX%bin;%PATH%" & exit /b 0 )
exit /b 1

:err_jdk
echo [ERREUR] JDK 17 ou plus recent introuvable (jpackage absent).
echo          Installez par exemple Eclipse Temurin 21 : https://adoptium.net
echo          puis definissez JAVA_HOME ou ajoutez %%JAVA_HOME%%\bin au PATH.
goto :fail
:err_nobuild
echo [ERREUR] Ni JAVAFX_JMODS ni Maven ne sont disponibles.
echo          Option 1 : telechargez "JavaFX Windows jmods" (21.x) sur https://gluonhq.com/products/javafx/
echo                     puis : set JAVAFX_JMODS=C:\chemin\javafx-jmods-21.0.5
echo          Option 2 : installez Maven (https://maven.apache.org) et ajoutez mvn au PATH.
goto :fail
:err_jmods
echo [ERREUR] %JAVAFX_JMODS%\javafx.controls.jmod introuvable.
echo          JAVAFX_JMODS doit pointer vers le dossier des fichiers .jmod (pas le SDK).
goto :fail
:err_compile
echo [ERREUR] La compilation a echoue (voir messages ci-dessus).
goto :fail
:err_wix
echo [ERREUR] WiX Toolset introuvable : necessaire uniquement pour "installer".
echo          JDK 17 a 23 : WiX 3.14 (https://github.com/wixtoolset/wix3/releases)
echo          JDK 24+     : WiX 3.14 ou WiX 4/5 (dotnet tool install --global wix)
echo          Sans WiX, lancez simplement build-exe.bat (version portable).
goto :fail
:err_package
echo [ERREUR] jpackage a echoue.
goto :fail
:err_generic
echo [ERREUR] Impossible de creer %WORK%.
goto :fail
:fail
echo.
endlocal
exit /b 1
