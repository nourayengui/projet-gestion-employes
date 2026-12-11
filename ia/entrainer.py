"""
entrainer.py - Entraine le modele "risque de rejet d'un dossier employe".

Deux sources de donnees :
  --source csv  (defaut) : donnees/employes.csv + donnees/enfants.csv (generer_donnees.py)
  --source db            : lit directement SQL Server (tables EMPLOYER_UNITE / ENFANT_UNITE)
                           chaine de connexion ODBC dans la variable d'environnement DB_CONN

Etapes :
  1. chargement + calcul des variables (features.py)
  2. comparaison de 3 algorithmes en validation croisee 5 plis (AUC)
  3. evaluation du modele retenu (LightGBM) sur un jeu de test de 20 %
  4. re-entrainement sur toutes les donnees etiquetees, sauvegarde du modele
  5. rapport (modele/rapport_entrainement.md) utilisable dans le memoire / PFE

Pourquoi LightGBM ? Des arbres de decision boostes gerent tres bien les variables
binaires et les valeurs manquantes, fonctionnent avec peu de donnees, sont rapides,
et surtout fournissent une EXPLICATION par dossier (contributions de chaque variable),
ce qui permet d'afficher "pourquoi" dans l'application.
"""
import argparse
import json
import os
from datetime import date
from pathlib import Path

import joblib
import numpy as np
import pandas as pd
from lightgbm import LGBMClassifier
from sklearn.ensemble import RandomForestClassifier
from sklearn.impute import SimpleImputer
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import (accuracy_score, confusion_matrix, f1_score, precision_score,
                             recall_score, roc_auc_score)
from sklearn.base import clone
from sklearn.model_selection import StratifiedKFold, cross_val_predict, cross_val_score, train_test_split
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import StandardScaler

from explication import contributions
from features import FEATURES, MESSAGES, _vide, construire_features

DOSSIER = Path(__file__).resolve().parent
SORTIE = DOSSIER / "modele"
GRAINE = 42

SQL_EMPLOYES = """
SELECT MATEMP AS matEmp, MATSER AS matSer, CODQUAL AS codQual, CATEG AS categ,
       DATNAISS AS dateNaissance, LIEUNAISS AS lieuNaissance, ADREMP AS adresse, CINEMP AS cin,
       DATCIN AS dateCin, NATIONALITE AS nationalite, NBRENF AS nombreEnfants, NUMCNSS AS numCnss,
       DATEMB AS dateEmbauche, Email AS email, TelFix AS telFixe, TelPort AS telPortable,
       Ville AS ville, Codpost AS codePostal, statut_dossier AS statut
FROM EMPLOYER_UNITE
"""
SQL_ENFANTS = "SELECT MATEMP AS matEmp, COUNT(*) AS n FROM ENFANT_UNITE GROUP BY MATEMP"


# ---------------------------------------------------------------- chargement
def charger_csv():
    emp = pd.read_csv(DOSSIER / "donnees" / "employes.csv", dtype=str, encoding="utf-8-sig")
    enf = pd.read_csv(DOSSIER / "donnees" / "enfants.csv", dtype=str, encoding="utf-8-sig")
    return emp, enf.groupby("matEmp").size().rename("n").reset_index()


def _requete(conn, sql):
    cur = conn.cursor()
    cur.execute(sql)
    colonnes = [c[0] for c in cur.description]
    return pd.DataFrame.from_records([tuple(r) for r in cur.fetchall()], columns=colonnes)


def charger_db():
    import pyodbc  # import tardif : inutile en mode csv

    chaine = os.environ.get("DB_CONN")
    if not chaine:
        raise SystemExit(
            "Variable d'environnement DB_CONN absente. Exemple (Windows, authentification Windows) :\n"
            '  set DB_CONN=DRIVER={ODBC Driver 17 for SQL Server};SERVER=localhost\\SQLEXPRESS;'
            "DATABASE=MaBase;Trusted_Connection=yes;TrustServerCertificate=yes")
    with pyodbc.connect(chaine) as conn:
        return _requete(conn, SQL_EMPLOYES), _requete(conn, SQL_ENFANTS)


def preparer(emp: pd.DataFrame, enf: pd.DataFrame) -> pd.DataFrame:
    emp = emp.copy()
    emp["nbEnfantsReels"] = emp["matEmp"].map(enf.set_index("matEmp")["n"]).fillna(0)
    cin = emp["cin"].map(lambda v: None if _vide(v) else str(v).strip())
    emp["cinDuplique"] = cin.notna() & cin.duplicated(keep=False)
    return emp


# ---------------------------------------------------------------- modeles
def logistique():
    return Pipeline([("imp", SimpleImputer(strategy="median")),
                     ("sc", StandardScaler()),
                     ("clf", LogisticRegression(C=1.0, max_iter=2000))])


def lgbm():
    # petit et regularise : peu de donnees => risque de sur-apprentissage.
    # min_child_samples doit rester bas : les anomalies (CIN duplique...) sont rares.
    return LGBMClassifier(n_estimators=150, learning_rate=0.05, num_leaves=4, min_child_samples=5,
                          reg_lambda=1.0, subsample=0.8, subsample_freq=1, colsample_bytree=1.0,
                          random_state=GRAINE, verbose=-1)


def random_forest():
    return Pipeline([("imp", SimpleImputer(strategy="median")),
                     ("clf", RandomForestClassifier(n_estimators=300, min_samples_leaf=5,
                                                    random_state=GRAINE, n_jobs=-1))])


# Modeles EXPLICABLES (candidats au service) + un modele de reference (comparaison seulement)
CANDIDATS_SERVIS = {"Regression logistique": logistique, "LightGBM": lgbm}
REFERENCE = {"Random Forest (reference)": random_forest}


def importances(modele, X):
    return contributions(modele, X).abs().mean().sort_values(ascending=False)


def meilleur_seuil(y, proba):
    """Seuil qui maximise le F1 sur des predictions hors-echantillon (borne entre 0.25 et 0.60)."""
    grille = np.arange(0.25, 0.61, 0.01)
    scores = [f1_score(y, (proba >= t).astype(int), zero_division=0) for t in grille]
    return round(float(grille[int(np.argmax(scores))]), 2)


# ---------------------------------------------------------------- main
def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--source", choices=["csv", "db"], default="csv")
    a = ap.parse_args()

    emp, enf = charger_csv() if a.source == "csv" else charger_db()
    emp = preparer(emp, enf)

    etiquetes = emp[emp["statut"].isin(["VALIDE", "REJETE"])]
    print(f"Source : {a.source} | employes : {len(emp)} | dossiers etiquetes (VALIDE/REJETE) : {len(etiquetes)}")
    if len(etiquetes) < 100 or etiquetes["statut"].nunique() < 2:
        raise SystemExit("Pas assez de dossiers etiquetes (>= 100, avec VALIDE et REJETE). "
                         "Executez sql/02_donnees_synthetiques.sql ou generer_donnees.py d'abord.")

    X = construire_features(etiquetes)
    y = (etiquetes["statut"] == "REJETE").astype(int)
    print(f"Taux de rejet observe : {y.mean():.1%}")

    Xtr, Xte, ytr, yte = train_test_split(X, y, test_size=0.2, stratify=y, random_state=GRAINE)

    # 1) comparaison des algorithmes (validation croisee 5 plis, sur le jeu d'entrainement)
    cv = StratifiedKFold(5, shuffle=True, random_state=GRAINE)
    comparaison = {}
    for nom, fabrique in {**CANDIDATS_SERVIS, **REFERENCE}.items():
        scores = cross_val_score(fabrique(), Xtr, ytr, cv=cv, scoring="roc_auc")
        comparaison[nom] = (scores.mean(), scores.std())
        print(f"  CV AUC  {nom:<26} {scores.mean():.3f} (+/- {scores.std():.3f})")

    # choix automatique du meilleur modele EXPLICABLE, avec regle de parcimonie :
    # a performance equivalente (ecart d'AUC < 0.01), on garde le plus simple (regression logistique).
    nom_retenu = "Regression logistique"
    if comparaison["LightGBM"][0] > comparaison["Regression logistique"][0] + 0.01:
        nom_retenu = "LightGBM"
    fabrique = CANDIDATS_SERVIS[nom_retenu]
    print(f"Modele retenu : {nom_retenu}")

    # seuil de decision choisi sur predictions hors-echantillon (jamais sur le test)
    oof = cross_val_predict(fabrique(), Xtr, ytr, cv=cv, method="predict_proba")[:, 1]
    seuil = meilleur_seuil(ytr, oof)
    print(f"Seuil de decision (max F1 hors-echantillon) : {seuil:.2f}")

    # 2) evaluation honnete sur le jeu de test
    m = fabrique().fit(Xtr, ytr)
    proba = m.predict_proba(Xte)[:, 1]
    pred = (proba >= seuil).astype(int)
    metriques = {
        "auc": float(roc_auc_score(yte, proba)),
        "accuracy": float(accuracy_score(yte, pred)),
        "precision": float(precision_score(yte, pred, zero_division=0)),
        "rappel": float(recall_score(yte, pred, zero_division=0)),
        "f1": float(f1_score(yte, pred, zero_division=0)),
        "seuil": seuil,
        "n_train": int(len(Xtr)), "n_test": int(len(Xte)),
    }
    tn, fp, fn, tp = confusion_matrix(yte, pred).ravel()
    print("Test : " + " | ".join(f"{k}={v:.3f}" for k, v in metriques.items() if isinstance(v, float)))
    print(f"Matrice de confusion  VP={tp}  FP={fp}  FN={fn}  VN={tn}")

    imp = importances(m, Xte)
    print("Variables les plus influentes :\n" + imp.head(8).round(3).to_string())

    # 3) modele final : toutes les donnees etiquetees
    final = fabrique().fit(X, y)
    tag = "logit" if nom_retenu.startswith("Regression") else "lgbm"
    version = f"{tag}-{date.today().isoformat()}"
    SORTIE.mkdir(exist_ok=True)
    joblib.dump({"model": final, "features": FEATURES, "seuil": seuil, "version": version, "algorithme": nom_retenu,
                 "metriques": metriques, "source": a.source}, SORTIE / "modele_rejet.joblib")
    (SORTIE / "metriques.json").write_text(json.dumps(metriques, indent=2), encoding="utf-8")

    # 4) rapport
    L = [f"# Rapport d'entrainement - {version}", "",
         f"- Source des donnees : **{a.source}**",
         f"- Modele retenu : **{nom_retenu}** (meilleur AUC en validation croisee parmi les modeles explicables ; a AUC equivalente, le plus simple est prefere)",
         f"- Dossiers etiquetes : {len(etiquetes)} (rejet : {y.mean():.1%})",
         f"- Jeu d'entrainement / test : {len(Xtr)} / {len(Xte)} (80/20, stratifie)", "",
         "## Comparaison des algorithmes (AUC, validation croisee 5 plis)", "",
         "| Algorithme | AUC moyen | ecart-type |", "|---|---|---|"]
    L += [f"| {n} | {s[0]:.3f} | {s[1]:.3f} |" for n, s in comparaison.items()]
    L += ["", f"## Performance sur le jeu de test (seuil de decision = {seuil:.2f})", "",
          "| Metrique | Valeur |", "|---|---|"]
    L += [f"| {k} | {v:.3f} |" for k, v in metriques.items() if isinstance(v, float)]
    L += ["", "Matrice de confusion (REJETE = classe positive) :", "",
          "| | Predit REJETE | Predit VALIDE |", "|---|---|---|",
          f"| Reel REJETE | {tp} | {fn} |", f"| Reel VALIDE | {fp} | {tn} |", "",
          "## Variables les plus influentes (contribution moyenne absolue, echelle log-odds)", "",
          "| Variable | Signification | Poids |", "|---|---|---|"]
    L += [f"| {f} | {MESSAGES.get(f, f)} | {v:.3f} |" for f, v in imp.head(10).items()]
    L += ["", "> Si la source est `csv`, les donnees sont FICTIVES : ces chiffres demontrent la chaine complete, "
          "pas la performance reelle. Re-entrainer avec `--source db` sur de vrais dossiers valides/rejetes."]
    (SORTIE / "rapport_entrainement.md").write_text("\n".join(L), encoding="utf-8")
    print(f"\nModele sauvegarde : {SORTIE / 'modele_rejet.joblib'}  (version {version})")
    print(f"Rapport : {SORTIE / 'rapport_entrainement.md'}")


if __name__ == "__main__":
    main()
