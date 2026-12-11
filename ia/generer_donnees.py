"""
generer_donnees.py - Fabrique des donnees FICTIVES d'employes et d'enfants.

Produit :
  donnees/employes.csv, donnees/enfants.csv   (pour entrainer sans base de donnees)
  ../sql/02_donnees_synthetiques.sql          (a executer dans SSMS pour remplir la base)

Les matricules fictifs commencent par "SYN" : ils sont faciles a reconnaitre et a
supprimer (voir sql/03_supprimer_donnees_synthetiques.sql).

HONNETETE (a mentionner dans le rapport) : le statut VALIDE / REJETE des dossiers
fictifs est tire au hasard selon un score de risque qui depend des anomalies du
dossier (CIN manquant, CNSS manquant, age impossible...). Le modele apprend donc ces
regles + du bruit : il demontre la chaine complete (donnees -> modele -> application),
mais il devra etre re-entraine sur de vrais dossiers pour etre fiable.

Usage :  python generer_donnees.py [--n 600] [--seed 42]
"""
import argparse
import json
import math
from datetime import date, timedelta
from pathlib import Path

import numpy as np
import pandas as pd

from features import FEATURES, construire_features

DOSSIER = Path(__file__).resolve().parent
REF = date(2026, 12, 10)  # "aujourd'hui" fixe pour des donnees reproductibles

PRENOMS_M = ["Mohamed", "Ahmed", "Ali", "Youssef", "Mehdi", "Amine", "Hamza", "Walid", "Sami", "Karim",
             "Slim", "Anis", "Nizar", "Fares", "Oussama", "Bilel", "Hichem", "Rami", "Khaled", "Zied",
             "Aymen", "Maher", "Wissem", "Lotfi", "Habib", "Nabil", "Marwen", "Seifeddine", "Ghassen", "Mokhtar"]
PRENOMS_F = ["Sana", "Rim", "Ines", "Amira", "Meriem", "Salma", "Yasmine", "Nour", "Hela", "Asma",
             "Sarra", "Ons", "Mariem", "Rania", "Emna", "Wafa", "Dorra", "Khawla", "Fatma", "Leila",
             "Imen", "Olfa", "Samia", "Nadia", "Houda", "Cyrine", "Rahma", "Aya", "Mouna", "Souad"]
NOMS = ["Ben Salah", "Trabelsi", "Gharbi", "Jebali", "Mejri", "Bouazizi", "Ben Ali", "Chaouch", "Hamdi", "Sassi",
        "Dridi", "Mansouri", "Khelifi", "Ayari", "Ferchichi", "Zouari", "Karoui", "Ben Youssef", "Belhadj",
        "Mabrouk", "Nasri", "Tlili", "Haddad", "Ben Amor", "Riahi", "Brahmi", "Bouslama", "Cherif", "Lahmar",
        "Maaloul", "Slimani", "Ben Hassen", "Saidi", "Oueslati", "Ben Mansour", "Zayani", "Hammami", "Msallem",
        "Kefi", "Ghanmi"]
VILLES = [("Tunis", "1000"), ("Ariana", "2080"), ("Ben Arous", "2013"), ("La Marsa", "2078"), ("Sfax", "3000"),
          ("Sousse", "4000"), ("Monastir", "5000"), ("Nabeul", "8000"), ("Bizerte", "7000"), ("Kairouan", "3100"),
          ("Gabes", "6000"), ("Mahdia", "5100"), ("Hammamet", "8050"), ("Manouba", "2010")]
RUES = ["Rue de la Republique", "Avenue Habib Bourguiba", "Rue Ibn Khaldoun", "Avenue de la Liberte",
        "Rue des Orangers", "Rue Farhat Hached", "Avenue Mohamed V", "Rue d'Alger", "Rue du Lac", "Cite El Khadra"]
NATIONALITES_AUTRES = ["Francaise", "Algerienne", "Libyenne"]

# Poids du score de risque de rejet (log-odds). Tire un statut REJETE avec la proba sigmoid(score).
POIDS = {
    "cin_manquant": 3.2, "cin_invalide": 2.8, "cin_duplique": 3.5, "cin_avant_majorite": 1.8,
    "cnss_manquant": 2.2, "email_manquant": 0.6, "email_invalide": 1.0,
    "tel_manquant": 0.9, "tel_invalide": 0.9, "adresse_manquante": 0.8,
    "service_manquant": 1.8, "qualification_manquante": 1.8, "categ_manquante": 0.8,
    "age_hors_plage": 3.0, "date_naissance_manquante": 2.5,
    "ecart_enfants": 1.4,
}
BASE = -3.2          # un dossier parfait est rejete dans ~4 % des cas (raisons non observees)
BRUIT_SIGMA = 0.6    # bruit : raisons de rejet que le modele ne peut pas voir


def sigmoid(z):
    return 1.0 / (1.0 + np.exp(-z))


def ajouter_annees(d: date, n: float) -> date:
    return d - timedelta(days=int(round(n * 365.25)))


def chiffres(rng, n, premier=None):
    s = "".join(str(int(x)) for x in rng.integers(0, 10, n))
    return (str(premier) + s[1:]) if premier is not None else s


def generer(n: int, seed: int):
    rng = np.random.default_rng(seed)
    ref = json.load(open(DOSSIER / "referentiels.json", encoding="utf-8"))
    categories = ref["categories"]

    # ------------------------------------------------------------ statuts / dates d'embauche
    # ~85 % de dossiers deja tranches (VALIDE/REJETE), ~15 % encore a decider.
    en_cours_types = np.array(["EN_ATTENTE"] * 8 + ["EN_COURS"] * 4 + ["NOUVEAU"] * 3)
    tranche = rng.random(n) > 0.15

    lignes, enfants = [], []
    cins_utilises = []
    noms_utilises = set()

    for i in range(n):
        mat = f"SYN{i + 1:04d}"
        sexe = "M" if rng.random() < 0.42 else "F"
        prenom = rng.choice(PRENOMS_M if sexe == "M" else PRENOMS_F)
        nom = rng.choice(NOMS)

        if tranche[i]:
            emb = date(2023, 1, 1) + timedelta(days=int(rng.integers(0, 1400)))   # 2023-01 -> 2026-10
        else:
            emb = date(2026, 10, 15) + timedelta(days=int(rng.integers(0, 55)))   # recents
        if emb > REF:
            emb = REF - timedelta(days=int(rng.integers(0, 20)))

        # Age a l'embauche : normal, avec quelques cas impossibles
        r = rng.random()
        if r < 0.04:
            age = rng.uniform(16.0, 17.9)
        elif r < 0.06:
            age = rng.uniform(66.0, 70.0)
        else:
            age = float(np.clip(rng.normal(32, 8), 19, 58))
        naiss = ajouter_annees(emb, age)

        # Situation familiale et enfants
        age_actuel = (REF - naiss).days / 365.25
        if age_actuel < 25:
            civil = rng.choice(["C", "M"], p=[0.92, 0.08])
        elif age_actuel < 35:
            civil = rng.choice(["C", "M", "D"], p=[0.40, 0.58, 0.02])
        else:
            civil = rng.choice(["C", "M", "D", "V"], p=[0.12, 0.78, 0.07, 0.03])
        if civil == "C":
            k = 0 if rng.random() < 0.95 else 1
        else:
            k = int(np.clip(rng.poisson(max(0.3, (age_actuel - 22) / 9)), 0, 6))

        # Enfants reels
        prenoms_enf = PRENOMS_M + PRENOMS_F
        dates_enf = []
        for _ in range(k):
            max_age_enf = max(0.0, min(25.0, age_actuel - 20.0))
            a = rng.uniform(0, max_age_enf)
            dates_enf.append(ajouter_annees(REF, a))
        dates_enf.sort()                                   # rang 1 = le plus age
        for rang, dn in enumerate(dates_enf, start=1):
            a_enf = (REF - dn).days / 365.25
            nom_enf = f"{rng.choice(prenoms_enf)} {nom}"
            while (mat, nom_enf) in noms_utilises:
                nom_enf = f"{rng.choice(prenoms_enf)} {nom}"
            noms_utilises.add((mat, nom_enf))
            if a_enf < 3:
                niv = "Non scolarise"
            elif a_enf < 6:
                niv = "Maternelle"
            elif a_enf < 12:
                niv = "Primaire"
            elif a_enf < 15:
                niv = "College"
            elif a_enf < 19:
                niv = "Lycee"
            else:
                niv = "Universitaire" if rng.random() < 0.7 else "Termine"
            enfants.append({
                "matEmp": mat, "nomEnf": nom_enf, "datNais": dn.isoformat(),
                "emploi": ("Employe" if (a_enf >= 22 and rng.random() < 0.4) else None),
                "nivScol": niv, "rang": rang,
                "enducap": bool(rng.random() < 0.03),
                "priseCharge": bool(a_enf < 21 or rng.random() < 0.2),
                "nonBoursier": bool(rng.random() < 0.5),
            })
        declare = k
        if rng.random() < 0.06:                            # incoherence declaree / reelle
            declare = max(0, k + int(rng.choice([-1, 1, 2] if k > 0 else [1, 2])))

        # CIN
        cin = chiffres(rng, 8, premier=rng.choice([0, 1]))
        while cin in cins_utilises:
            cin = chiffres(rng, 8, premier=rng.choice([0, 1]))
        if cins_utilises and rng.random() < 0.03:
            cin = str(rng.choice(cins_utilises))           # doublon volontaire
        elif rng.random() < 0.04:
            cin = chiffres(rng, int(rng.choice([7, 9])))   # CIN invalide
        elif rng.random() < 0.035:
            cin = None                                     # CIN manquant
        if cin is not None:
            cins_utilises.append(cin)

        majorite = ajouter_annees(naiss, -18.0)                       # 18e anniversaire
        date_cin = ajouter_annees(naiss, -rng.uniform(18.5, 40.0))
        if date_cin > REF - timedelta(days=30):
            date_cin = REF - timedelta(days=int(rng.integers(30, 400)))
        date_cin = max(date_cin, majorite + timedelta(days=1))        # coherent par defaut
        if date_cin > REF:
            date_cin = REF
        if rng.random() < 0.03:
            date_cin = ajouter_annees(naiss, -rng.uniform(5.0, 17.0))   # CIN avant 18 ans
        if cin is None:
            date_cin = None

        cnss = None if rng.random() < 0.08 else f"{chiffres(rng, 8)}-{chiffres(rng, 2)}"
        date_cnss = None if cnss is None else emb - timedelta(days=int(rng.integers(0, 40)))

        if rng.random() < 0.08:
            email = None
        elif rng.random() < 0.03:
            email = f"{prenom.lower()}.{nom.lower().replace(' ', '')}gmail.com"   # sans @
        else:
            email = f"{prenom.lower()}.{nom.lower().replace(' ', '')}{int(rng.integers(1, 99))}@gmail.com"

        if rng.random() < 0.06:
            tel_port = None
        elif rng.random() < 0.03:
            tel_port = chiffres(rng, 7)
        else:
            tel_port = str(rng.choice(["2", "5", "9", "4"])) + chiffres(rng, 7)
        tel_fixe = ("7" + chiffres(rng, 7)) if rng.random() < 0.4 else None

        ville, cp = VILLES[int(rng.integers(0, len(VILLES)))]
        adresse = None if rng.random() < 0.07 else f"{int(rng.integers(1, 120))} {rng.choice(RUES)}"
        lieu = None if rng.random() < 0.02 else VILLES[int(rng.integers(0, len(VILLES)))][0]
        nationalite = None if rng.random() < 0.02 else ("Tunisienne" if rng.random() < 0.96 else rng.choice(NATIONALITES_AUTRES))
        categ = None if rng.random() < 0.04 else rng.choice(categories, p=[0.45, 0.40, 0.15])
        serv_ok = rng.random() >= 0.03
        qual_ok = rng.random() >= 0.03
        if rng.random() < 0.02:
            ville, cp = None, None

        lignes.append({
            "matEmp": mat,
            "svcOk": serv_ok, "qualOk": qual_ok,                   # (resolu en SQL a partir des vraies listes)
            "matSer": ("SERVICE" if serv_ok else None),            # valeur factice pour le calcul des variables
            "codQual": ("QUALIF" if qual_ok else None),
            "categ": categ, "echelon": "0",
            "nom": nom, "prenom": prenom,
            "dateNaissance": naiss.isoformat(), "lieuNaissance": lieu, "adresse": adresse,
            "cin": cin, "dateCin": date_cin.isoformat() if date_cin else None,
            "nationalite": nationalite, "sexe": sexe, "situationMatrimoniale": civil,
            "nombreEnfants": int(declare), "numCnss": cnss,
            "dateCnss": date_cnss.isoformat() if date_cnss else None,
            "dateEmbauche": emb.isoformat(), "email": email, "telFixe": tel_fixe, "telPortable": tel_port,
            "ville": ville, "codePostal": cp,
            "_nbEnfantsReels": k,
        })

    emp = pd.DataFrame(lignes)

    # ------------------------------------------------------------ doublons de CIN, variables, etiquettes
    emp["nbEnfantsReels"] = emp["_nbEnfantsReels"]
    cin_ok = emp["cin"].notna()
    emp["cinDuplique"] = cin_ok & emp["cin"].duplicated(keep=False)
    X = construire_features(emp)
    z = BASE + sum(POIDS[c] * X[c] for c in POIDS) + rng.normal(0, BRUIT_SIGMA, len(emp))
    rejete = rng.random(len(emp)) < sigmoid(z)

    statut = []
    for i in range(len(emp)):
        if tranche[i]:
            statut.append("REJETE" if rejete[i] else "VALIDE")
        else:
            statut.append(str(rng.choice(en_cours_types)))
    emp["statut"] = statut

    return emp.drop(columns=["_nbEnfantsReels", "nbEnfantsReels", "cinDuplique"]), pd.DataFrame(enfants), X, rejete, tranche


# ------------------------------------------------------------------ ecriture SQL
def sq(v):
    """Litteral T-SQL pour une chaine (NULL si vide)."""
    if v is None or (isinstance(v, float) and math.isnan(v)):
        return "NULL"
    return "N'" + str(v).replace("'", "''") + "'"


def sd(v):
    """Litteral date au format sur YYYYMMDD."""
    if v is None or (isinstance(v, float) and math.isnan(v)):
        return "NULL"
    return "'" + str(v).replace("-", "") + "'"


def ecrire_sql(emp: pd.DataFrame, enf: pd.DataFrame, chemin: Path):
    ref = json.load(open(DOSSIER / "referentiels.json", encoding="utf-8"))
    L = []
    L.append("""/* =====================================================================
   02_donnees_synthetiques.sql  -  DONNEES FICTIVES (generees par generer_donnees.py)
   Insere {ne} employes (matricules SYN0001...) et {nf} enfants.
   - Re-executable : supprime d'abord les anciennes lignes SYN%.
   - Tout est dans une transaction : en cas d'erreur, rien n'est insere.
   - Pour tout supprimer plus tard : 03_supprimer_donnees_synthetiques.sql

   Si vous obtenez une erreur de CLE ETRANGERE sur MATSER / CODQUAL :
   mettez @UTILISER_LISTES_FORMULAIRE a 0 (le script reutilisera alors les
   services / qualifications deja presents dans EMPLOYER_UNITE).
   ===================================================================== */
SET NOCOUNT ON;
DECLARE @UTILISER_LISTES_FORMULAIRE BIT = 1;

BEGIN TRY
BEGIN TRANSACTION;

DELETE FROM ENFANT_UNITE   WHERE MATEMP LIKE 'SYN%';
DELETE FROM EMPLOYER_UNITE WHERE MATEMP LIKE 'SYN%';

/* ---- listes de services / qualifications ---- */
CREATE TABLE #svc  (rn INT IDENTITY(1,1) PRIMARY KEY, val NVARCHAR(150));
CREATE TABLE #qual (rn INT IDENTITY(1,1) PRIMARY KEY, val NVARCHAR(150));

IF @UTILISER_LISTES_FORMULAIRE = 1
BEGIN
    INSERT INTO #svc(val) VALUES
{svc};
    INSERT INTO #qual(val) VALUES
{qual};
END
ELSE
BEGIN
    INSERT INTO #svc(val)  SELECT DISTINCT MATSER  FROM EMPLOYER_UNITE WHERE MATSER  IS NOT NULL;
    INSERT INTO #qual(val) SELECT DISTINCT CODQUAL FROM EMPLOYER_UNITE WHERE CODQUAL IS NOT NULL;
END

DECLARE @nSvc INT  = (SELECT COUNT(*) FROM #svc);
DECLARE @nQual INT = (SELECT COUNT(*) FROM #qual);
IF @nSvc = 0 OR @nQual = 0 THROW 50001, 'Aucun service/qualification disponible : mettez @UTILISER_LISTES_FORMULAIRE a 1.', 1;

/* ---- employes (table temporaire, puis insertion avec choix du service) ---- */
CREATE TABLE #syn (
    MATEMP VARCHAR(10) NOT NULL PRIMARY KEY, SVC_OK BIT, QUAL_OK BIT, CATEG VARCHAR(15) NULL,
    NOMEMP NVARCHAR(150), PRENEMP NVARCHAR(150), DATNAISS DATE NULL, LIEUNAISS NVARCHAR(150) NULL,
    ADREMP NVARCHAR(100) NULL, CINEMP VARCHAR(10) NULL, DATCIN DATE NULL, NATIONALITE NVARCHAR(50) NULL,
    SEXEMP CHAR(1), ECIVIL CHAR(1), NBRENF INT, NUMCNSS VARCHAR(15) NULL, DATCNSS DATE NULL, DATEMB DATE,
    EMAIL NVARCHAR(150) NULL, TELFIX VARCHAR(30) NULL, TELPORT VARCHAR(30) NULL,
    VILLE NVARCHAR(100) NULL, CODPOST VARCHAR(10) NULL, STATUT VARCHAR(20)
);
""".format(ne=len(emp), nf=len(enf),
           svc=",\n".join(f"        ({sq(v)})" for v in ref["services"]),
           qual=",\n".join(f"        ({sq(v)})" for v in ref["qualifications"])))

    cols = ("MATEMP, SVC_OK, QUAL_OK, CATEG, NOMEMP, PRENEMP, DATNAISS, LIEUNAISS, ADREMP, CINEMP, DATCIN, "
            "NATIONALITE, SEXEMP, ECIVIL, NBRENF, NUMCNSS, DATCNSS, DATEMB, EMAIL, TELFIX, TELPORT, VILLE, CODPOST, STATUT")
    rows = []
    for r in emp.itertuples(index=False):
        rows.append("(" + ", ".join([
            sq(r.matEmp), "1" if r.svcOk else "0", "1" if r.qualOk else "0", sq(r.categ),
            sq(r.nom), sq(r.prenom), sd(r.dateNaissance), sq(r.lieuNaissance), sq(r.adresse), sq(r.cin),
            sd(r.dateCin), sq(r.nationalite), sq(r.sexe), sq(r.situationMatrimoniale), str(int(r.nombreEnfants)),
            sq(r.numCnss), sd(r.dateCnss), sd(r.dateEmbauche), sq(r.email), sq(r.telFixe), sq(r.telPortable),
            sq(r.ville), sq(r.codePostal), sq(r.statut)]) + ")")
    for i in range(0, len(rows), 200):
        L.append(f"INSERT INTO #syn ({cols}) VALUES\n" + ",\n".join(rows[i:i + 200]) + ";\n")

    L.append("""INSERT INTO EMPLOYER_UNITE
    (MATEMP, MATSER, CODQUAL, CATEG, ECH, NOMEMP, PRENEMP, DATNAISS, LIEUNAISS, ADREMP, CINEMP, DATCIN,
     NATIONALITE, SEXEMP, ECIVIL, NBRENF, NUMCNSS, DATCNSS, DATEMB, Email, TelFix, TelPort, Ville, Codpost, statut_dossier)
SELECT
    s.MATEMP,
    CASE WHEN s.SVC_OK  = 1 THEN (SELECT v.val FROM #svc  v WHERE v.rn = 1 + ABS(CHECKSUM(s.MATEMP))        % @nSvc)  END,
    CASE WHEN s.QUAL_OK = 1 THEN (SELECT v.val FROM #qual v WHERE v.rn = 1 + ABS(CHECKSUM(s.MATEMP + 'q')) % @nQual) END,
    s.CATEG, '0', s.NOMEMP, s.PRENEMP, s.DATNAISS, s.LIEUNAISS, s.ADREMP, s.CINEMP, s.DATCIN,
    s.NATIONALITE, s.SEXEMP, s.ECIVIL, s.NBRENF, s.NUMCNSS, s.DATCNSS, s.DATEMB, s.EMAIL, s.TELFIX, s.TELPORT,
    s.VILLE, s.CODPOST, s.STATUT
FROM #syn s;
""")

    # enfants
    ecols = "MATEMP, NOMENF, DATNAIS, EMPLOI, NIVSCOL, RANG, ENDUCAP, PRISECHARGE, NonBoursier"
    erows = []
    for r in enf.itertuples(index=False):
        erows.append("(" + ", ".join([
            sq(r.matEmp), sq(r.nomEnf), sd(r.datNais), sq(r.emploi), sq(r.nivScol), str(int(r.rang)),
            "1" if r.enducap else "0", "1" if r.priseCharge else "0", "1" if r.nonBoursier else "0"]) + ")")
    for i in range(0, len(erows), 200):
        L.append(f"INSERT INTO ENFANT_UNITE ({ecols}) VALUES\n" + ",\n".join(erows[i:i + 200]) + ";\n")

    L.append("""DROP TABLE #syn; DROP TABLE #svc; DROP TABLE #qual;

COMMIT TRANSACTION;

PRINT 'OK : donnees synthetiques inserees.';
SELECT statut_dossier, COUNT(*) AS nombre FROM EMPLOYER_UNITE WHERE MATEMP LIKE 'SYN%' GROUP BY statut_dossier;
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION;
    PRINT 'ERREUR - rien n''a ete insere : ' + ERROR_MESSAGE();
END CATCH
""")
    chemin.write_text("\n".join(L), encoding="utf-8-sig")   # BOM : SSMS affiche bien les accents


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--n", type=int, default=600, help="nombre d'employes fictifs")
    ap.add_argument("--seed", type=int, default=42)
    a = ap.parse_args()

    emp, enf, X, rejete, tranche = generer(a.n, a.seed)

    out = DOSSIER / "donnees"
    out.mkdir(exist_ok=True)
    emp_csv = emp.drop(columns=["svcOk", "qualOk"]).copy()
    # Dans le CSV, on remplace les valeurs factices par de vrais services / qualifications
    ref = json.load(open(DOSSIER / "referentiels.json", encoding="utf-8"))
    rng2 = np.random.default_rng(a.seed + 1)
    emp_csv["matSer"] = [str(rng2.choice(ref["services"])) if ok else None for ok in emp["svcOk"]]
    emp_csv["codQual"] = [str(rng2.choice(ref["qualifications"])) if ok else None for ok in emp["qualOk"]]
    emp_csv.to_csv(out / "employes.csv", index=False, encoding="utf-8-sig")
    enf.to_csv(out / "enfants.csv", index=False, encoding="utf-8-sig")
    ecrire_sql(emp, enf, DOSSIER.parent / "sql" / "02_donnees_synthetiques.sql")

    n_tr = int(tranche.sum())
    print(f"{len(emp)} employes, {len(enf)} enfants generes (seed={a.seed}).")
    print(f"Dossiers tranches : {n_tr}  |  taux de rejet : {rejete[tranche].mean():.1%}")
    print(emp["statut"].value_counts().to_string())
    print("Fichiers : donnees/employes.csv, donnees/enfants.csv, ../sql/02_donnees_synthetiques.sql")


if __name__ == "__main__":
    main()
