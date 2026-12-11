@echo off
REM Entraine le modele sur les donnees CSV (sans acces a la base)
cd /d %~dp0
call .venv\Scripts\activate
python entrainer.py --source csv
pause
