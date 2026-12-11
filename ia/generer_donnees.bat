@echo off
REM Regenere les donnees fictives (CSV + sql\02_donnees_synthetiques.sql)
cd /d %~dp0
call .venv\Scripts\activate
python generer_donnees.py --n 600 --seed 42
pause
