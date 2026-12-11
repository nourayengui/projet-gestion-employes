@echo off
REM Entraine le modele directement sur la base SQL Server.
REM >>> MODIFIEZ la ligne SERVER / DATABASE ci-dessous (voir spring.datasource.url dans application.properties)
REM     Authentification Windows : Trusted_Connection=yes
REM     Authentification SQL     : remplacez par UID=votre_user;PWD=votre_mot_de_passe;
cd /d %~dp0
call .venv\Scripts\activate
set DB_CONN=DRIVER={ODBC Driver 17 for SQL Server};SERVER=localhost\SQLEXPRESS;DATABASE=NOM_DE_VOTRE_BASE;Trusted_Connection=yes;TrustServerCertificate=yes
python entrainer.py --source db
pause
