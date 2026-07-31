@echo off
where mvn >nul 2>nul || (echo Maven 3.9+ is required.& exit /b 1)
mvn %*
