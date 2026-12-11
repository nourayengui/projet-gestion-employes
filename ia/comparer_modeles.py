"""
comparer_modeles.py - Justifie le choix du modele (a lancer depuis le dossier python/).

  python comparer_modeles.py

Compare regression logistique / LightGBM / Random Forest sur les memes dossiers etiquetes :
  1) validation croisee repetee 10 x 5 plis (AUC, PR-AUC, Brier)  -> 50 evaluations par modele
  2) difference appariee LightGBM - logistique (part de decoupages gagnes)
  3) AUC sur le jeu de test avec intervalle de confiance bootstrap a 95 %
Les chiffres des slides (choix du modele) viennent de ce script (source : donnees/*.csv).
"""
import warnings
import numpy as np
from sklearn.metrics import roc_auc_score
from sklearn.model_selection import RepeatedStratifiedKFold, cross_validate, train_test_split

import entrainer as E
from features import construire_features

warnings.filterwarnings("ignore")
emp, enf = E.charger_csv()
emp = E.preparer(emp, enf)
et = emp[emp["statut"].isin(["VALIDE", "REJETE"])]
X = construire_features(et)
y = (et["statut"] == "REJETE").astype(int)
Xtr, Xte, ytr, yte = train_test_split(X, y, test_size=0.2, stratify=y, random_state=E.GRAINE)
print(f"{len(X)} dossiers etiquetes | apprentissage {len(Xtr)} | test {len(Xte)} ({int(yte.sum())} rejets)\n")

modeles = {"Logistique": E.logistique, "LightGBM": E.lgbm, "Random Forest": E.random_forest}
cv = RepeatedStratifiedKFold(n_splits=5, n_repeats=10, random_state=42)
res = {}
for nom, f in modeles.items():
    r = cross_validate(f(), Xtr, ytr, cv=cv, scoring={"auc": "roc_auc", "ap": "average_precision",
                                                       "brier": "neg_brier_score"})
    res[nom] = r
    print(f"{nom:14s} AUC {r['test_auc'].mean():.3f} +/- {r['test_auc'].std():.3f} | "
          f"PR-AUC {r['test_ap'].mean():.3f} | Brier {-r['test_brier'].mean():.3f}")

print()
for nom in ("LightGBM", "Random Forest"):
    d = res[nom]["test_auc"] - res["Logistique"]["test_auc"]
    print(f"{nom} - Logistique : ecart moyen {d.mean():+.4f} | {np.mean(d > 0):.0%} de decoupages gagnes")

pl = E.logistique().fit(Xtr, ytr).predict_proba(Xte)[:, 1]
yt = yte.values
rng = np.random.default_rng(0)
aucs = []
for _ in range(3000):
    i = rng.integers(0, len(yt), len(yt))
    if yt[i].min() != yt[i].max():
        aucs.append(roc_auc_score(yt[i], pl[i]))
lo, hi = np.percentile(aucs, [2.5, 97.5])
print(f"\nTest (logistique) : AUC {roc_auc_score(yt, pl):.3f} | IC 95 % bootstrap [{lo:.2f} ; {hi:.2f}]")
