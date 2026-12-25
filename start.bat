@echo off
cd /d "%~dp0"
java -Xmx512M -Dfile.encoding=UTF-8 -jar arkserver.jar --host 0.0.0.0 --port 8100 --gm-host 127.0.0.1 --gm-port 8300 %*
pause
