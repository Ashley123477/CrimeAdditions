@echo off
setlocal
python "%~dp0tools\run_offline_integrations.py" %*
exit /b %ERRORLEVEL%
