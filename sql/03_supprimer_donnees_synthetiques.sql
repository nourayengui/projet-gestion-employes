/* =====================================================================
   03_supprimer_donnees_synthetiques.sql
   Supprime TOUTES les donnees fictives (matricules commencant par SYN)
   et leurs predictions. Vos vraies donnees (EMP...) ne sont pas touchees.
   ===================================================================== */
BEGIN TRY
    BEGIN TRANSACTION;

    DELETE FROM dbo.ENFANT_UNITE   WHERE MATEMP LIKE 'SYN%';
    DELETE FROM dbo.EMPLOYER_UNITE WHERE MATEMP LIKE 'SYN%';

    IF OBJECT_ID('dbo.PREDICTION_IA', 'U') IS NOT NULL
        DELETE FROM dbo.PREDICTION_IA WHERE MATEMP LIKE 'SYN%';

    COMMIT TRANSACTION;
    PRINT 'Donnees synthetiques supprimees.';
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION;
    PRINT 'ERREUR : ' + ERROR_MESSAGE();
END CATCH
