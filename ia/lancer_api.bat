@echo off
REM Demarre le service IA sur http://127.0.0.1:8000  (laisser cette fenetre ouverte)
REM Documentation interactive : http://127.0.0.1:8000/docs
cd /d %~dp0
call .venv\Scripts\activate
uvicorn api:app --host 127.0.0.1 --port 8000
pause
