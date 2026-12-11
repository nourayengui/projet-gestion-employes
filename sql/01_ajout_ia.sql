/* =====================================================================
   01_ajout_ia.sql  -  Ajouts en base de donnees pour le module IA
   Base : SQL Server.   A executer UNE fois dans SSMS (sur votre base).
   ---------------------------------------------------------------------
   Table PREDICTION_IA : historique des recommandations du modele
   (utile pour l'audit, le rapport PFE et le re-entrainement futur).
   Aucune cle etrangere volontairement : on peut supprimer des employes
   de test sans bloquer.
   ===================================================================== */

IF OBJECT_ID('dbo.PREDICTION_IA', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.PREDICTION_IA (
        ID_PREDICTION    INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
        MATEMP           VARCHAR(10)   NOT NULL,   -- matricule de l'employe analyse
        DECISION         VARCHAR(10)   NOT NULL,   -- 'VALIDER' ou 'REJETER'
        PROBA_REJET      FLOAT         NOT NULL,   -- probabilite de rejet (0 a 1)
        NIVEAU_RISQUE    VARCHAR(10)   NULL,       -- FAIBLE / MOYEN / ELEVE
        RAISONS          VARCHAR(1000) NULL,       -- explications, separees par " | "
        VERSION_MODELE   VARCHAR(40)   NULL,       -- ex. lgbm-2026-12-10
        DATE_PREDICTION  DATETIME2     NOT NULL CONSTRAINT DF_PREDICTION_IA_DATE DEFAULT SYSDATETIME()
    );

    CREATE INDEX IX_PREDICTION_IA_MATEMP
        ON dbo.PREDICTION_IA (MATEMP, DATE_PREDICTION DESC);

    PRINT 'Table PREDICTION_IA creee.';
END
ELSE
    PRINT 'Table PREDICTION_IA deja presente : rien a faire.';
