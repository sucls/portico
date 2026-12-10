@echo off
REM local launcher. CLIENT_SECRET comes from .env.local (git-ignored) or the environment.
cd /d %~dp0

if exist .env.local (
  for /f "usebackq tokens=1,* delims==" %%A in (`findstr /v /b "#" .env.local`) do set "%%A=%%B"
)

if not defined PORT set PORT=9600
if not defined ISSUER set ISSUER=http://localhost:9000
if not defined CLIENT_ID set CLIENT_ID=demo-third-party-java

if "%CLIENT_SECRET%"=="" (
  echo CLIENT_SECRET is missing: put it in .env.local or set it in the environment.
  exit /b 1
)

java -jar target\demo-third-party-java.jar
