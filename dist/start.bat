@echo off
setlocal EnableExtensions
cd /d "%~dp0"
chcp 65001 >nul 2>&1
title QuestRooms

where java >nul 2>&1
if errorlevel 1 goto nojava

java --module-path "%~dp0javafx-lib" --add-modules javafx.controls,javafx.fxml -jar "%~dp0QuestRooms.jar"
if errorlevel 1 goto failed

exit /b 0

:nojava
echo.
echo Java ne znaydeno. Vstanovit Java 21+:
echo https://adoptium.net/
goto end

:failed
echo.
echo Pomylka zapusku! Potribna Java 21 abo novisha.
echo https://adoptium.net/
goto end

:end
pause
exit /b 1
