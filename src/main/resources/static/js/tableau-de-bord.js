/* ==========================================================
   Graphiques du tableau de bord (Chart.js)
   La variable "donnees" est définie dans tableau-de-bord.html
   ========================================================== */

(function () {
    const couleurs = ['#1f4e79', '#2e86c1', '#48c9b0', '#f5b041', '#eb984e', '#af7ac5', '#85929e'];

    const optionsCommunes = {
        responsive: true,
        maintainAspectRatio: false,
        plugins: { legend: { position: 'bottom' } }
    };

    function graphique(id, type, serie, options) {
        const canvas = document.getElementById(id);
        if (!canvas || !serie) return;
        new Chart(canvas, {
            type: type,
            data: {
                labels: serie.labels,
                datasets: [{
                    data: serie.data,
                    backgroundColor: type === 'bar' ? '#2e86c1' : couleurs,
                    borderRadius: type === 'bar' ? 6 : 0
                }]
            },
            options: Object.assign({}, optionsCommunes, options || {})
        });
    }

    const sansLegende = {
        plugins: { legend: { display: false } },
        scales: { y: { beginAtZero: true, ticks: { precision: 0 } } }
    };

    graphique('graphSexe', 'doughnut', donnees.sexe);
    graphique('graphServices', 'bar', donnees.services, sansLegende);
    graphique('graphQualifs', 'pie', donnees.qualifs);
    graphique('graphEnfants', 'bar', donnees.enfants, sansLegende);
})();
