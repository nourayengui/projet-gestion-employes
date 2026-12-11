@echo off
REM Cree l'environnement Python local (.venv) et installe les bibliotheques. A faire UNE fois.
cd /d %~dp0
python -m venv .venv
call .venv\Scripts\activate
python -m pip install --upgrade pip
pip install -r requirements.txt
echo.
echo Installation terminee.
pause
