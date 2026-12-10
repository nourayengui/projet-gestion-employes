/* ==========================================================
   Formulaire d'ajout d'un employé :
   ajout / suppression dynamique des lignes "enfants" et "expériences".
   ========================================================== */

(function () {

    /** Ajoute une ligne dans le tableau dont l'id est donné, à partir du <template> associé. */
    function ajouterLigne(idTableau) {
        const modele = document.getElementById('modele-' + idTableau);
        const tbody = document.getElementById(idTableau);
        if (!modele || !tbody) return;
        tbody.appendChild(modele.content.cloneNode(true));
    }

    // Boutons "+ Ajouter ..."
    document.querySelectorAll('[data-ajouter-ligne]').forEach(function (bouton) {
        bouton.addEventListener('click', function () {
            ajouterLigne(bouton.dataset.ajouterLigne);
        });
    });

    document.addEventListener('click', function (e) {
        // Bouton "✕" : supprime la ligne
        if (e.target.matches('[data-supprimer-ligne]')) {
            e.target.closest('tr').remove();
        }
    });

    document.addEventListener('change', function (e) {
        // Case à cocher : recopie l'état dans le champ caché voisin ("true" / "false")
        if (e.target.matches('input[type=checkbox][data-cible]')) {
            const cache = e.target.parentElement.querySelector('input[type=hidden]');
            if (cache) cache.value = e.target.checked ? 'true' : 'false';
        }
    });

    // Une ligne vide de chaque type au chargement
    ajouterLigne('enfants');
    ajouterLigne('experiences');
})();
