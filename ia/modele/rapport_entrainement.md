# Rapport d'entrainement - logit-2026-12-10

- Source des donnees : **csv**
- Modele retenu : **Regression logistique** (meilleur AUC en validation croisee parmi les modeles explicables ; a AUC equivalente, le plus simple est prefere)
- Dossiers etiquetes : 499 (rejet : 20.4%)
- Jeu d'entrainement / test : 399 / 100 (80/20, stratifie)

## Comparaison des algorithmes (AUC, validation croisee 5 plis)

| Algorithme | AUC moyen | ecart-type |
|---|---|---|
| Regression logistique | 0.805 | 0.037 |
| LightGBM | 0.814 | 0.035 |
| Random Forest (reference) | 0.815 | 0.025 |

## Performance sur le jeu de test (seuil de decision = 0.30)

| Metrique | Valeur |
|---|---|
| auc | 0.866 |
| accuracy | 0.810 |
| precision | 0.522 |
| rappel | 0.600 |
| f1 | 0.558 |
| seuil | 0.300 |

Matrice de confusion (REJETE = classe positive) :

| | Predit REJETE | Predit VALIDE |
|---|---|---|
| Reel REJETE | 12 | 8 |
| Reel VALIDE | 11 | 69 |

## Variables les plus influentes (contribution moyenne absolue, echelle log-odds)

| Variable | Signification | Poids |
|---|---|---|
| nb_champs_manquants | Dossier incomplet (plusieurs champs vides) | 0.624 |
| cin_duplique | CIN deja utilise par un autre employe | 0.366 |
| age_hors_plage | Age a l'embauche hors de la plage 18-65 ans | 0.339 |
| cnss_manquant | Numero CNSS non renseigne | 0.335 |
| categ_manquante | Categorie non renseignee | 0.295 |
| adresse_manquante | Adresse non renseignee | 0.233 |
| service_manquant | Service non renseigne | 0.213 |
| ecart_enfants | Nombre d'enfants declare different du nombre d'enfants enregistres | 0.208 |
| cin_manquant | CIN non renseigne | 0.196 |
| cin_invalide | CIN invalide (8 chiffres attendus) | 0.192 |

> Si la source est `csv`, les donnees sont FICTIVES : ces chiffres demontrent la chaine complete, pas la performance reelle. Re-entrainer avec `--source db` sur de vrais dossiers valides/rejetes.