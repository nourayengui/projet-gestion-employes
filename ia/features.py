"""
features.py - Construction des variables (features) du modele.

Ce fichier est utilise A L'IDENTIQUE par :
  - generer_donnees.py (pour fabriquer des etiquettes realistes),
  - entrainer.py       (apprentissage),
  - api.py             (prediction en production).
Une seule definition => pas de decalage entre entrainement et prediction.

Choix de conception :
  * Seules des variables "qualite / coherence du dossier" sont utilisees.
  * Le SEXE, le nom, le prenom et la nationalite ne sont VOLONTAIREMENT PAS
    utilises : une decision d'aide a la validation ne doit pas discriminer.
  * Le statut du dossier et le nombre de jours en attente ne sont pas
    utilises non plus (ils sont connus APRES la decision : fuite de donnees).
"""
import re

import numpy as np
import pandas as pd

# Colonnes brutes attendues (noms identiques aux champs de l'entite Java Employe)
COLONNES_BRUTES = [
    "matEmp", "matSer", "codQual", "categ", "dateNaissance", "lieuNaissance",
    "adresse", "cin", "dateCin", "nationalite", "nombreEnfants", "numCnss",
    "dateEmbauche", "email", "telFixe", "telPortable", "ville", "codePostal",
    # colonnes calculees en dehors de la table EMPLOYER_UNITE :
    "nbEnfantsReels",   # nombre de lignes dans ENFANT_UNITE
    "cinDuplique",      # le CIN existe deja chez un autre employe
]

# Champs dont l'absence compte dans "nb_champs_manquants"
CHAMPS_DOSSIER = [
    "cin", "numCnss", "email", "telPortable", "adresse", "ville", "codePostal",
    "lieuNaissance", "nationalite", "matSer", "codQual", "categ", "dateNaissance",
]

FEATURES = [
    "age_hors_plage",
    "date_naissance_manquante",
    "cin_manquant",
    "cin_invalide",
    "cin_duplique",
    "cin_avant_majorite",
    "cnss_manquant",
    "email_manquant",
    "email_invalide",
    "tel_manquant",
    "tel_invalide",
    "adresse_manquante",
    "service_manquant",
    "qualification_manquante",
    "categ_manquante",
    "ecart_enfants",
    "nb_champs_manquants",
]

# Message affiche a l'utilisateur quand une variable pese dans la decision
MESSAGES = {
    "age_hors_plage": "Age a l'embauche hors de la plage 18-65 ans",
    "date_naissance_manquante": "Date de naissance non renseignee",
    "cin_manquant": "CIN non renseigne",
    "cin_invalide": "CIN invalide (8 chiffres attendus)",
    "cin_duplique": "CIN deja utilise par un autre employe",
    "cin_avant_majorite": "Date du CIN anterieure aux 18 ans de l'employe",
    "cnss_manquant": "Numero CNSS non renseigne",
    "email_manquant": "Email non renseigne",
    "email_invalide": "Email invalide",
    "tel_manquant": "Aucun telephone renseigne",
    "tel_invalide": "Telephone portable invalide (8 chiffres attendus)",
    "adresse_manquante": "Adresse non renseignee",
    "service_manquant": "Service non renseigne",
    "qualification_manquante": "Qualification non renseignee",
    "categ_manquante": "Categorie non renseignee",
    "ecart_enfants": "Nombre d'enfants declare different du nombre d'enfants enregistres",
    "nb_champs_manquants": "Dossier incomplet (plusieurs champs vides)",
}

_RE_EMAIL = re.compile(r"^[^@\s]+@[^@\s]+\.[^@\s]+$")


def _vide(v) -> bool:
    """Vrai si la valeur est absente (None, NaN, NaT ou chaine blanche)."""
    if v is None:
        return True
    if isinstance(v, str):
        return v.strip() == ""
    try:
        return bool(pd.isna(v))
    except (TypeError, ValueError):
        return False


def _chiffres(v) -> str:
    return re.sub(r"\D", "", str(v))


def _cin_valide(v) -> bool:
    return (not _vide(v)) and str(v).strip().isdigit() and len(str(v).strip()) == 8


def _tel_valide(v) -> bool:
    d = _chiffres(v)
    if len(d) == 11 and d.startswith("216"):
        d = d[3:]
    return len(d) == 8


def _email_valide(v) -> bool:
    return (not _vide(v)) and bool(_RE_EMAIL.match(str(v).strip()))


def construire_features(df: pd.DataFrame) -> pd.DataFrame:
    """Transforme les colonnes brutes d'employes en variables du modele."""
    d = df.copy()
    for c in COLONNES_BRUTES:
        if c not in d.columns:
            d[c] = None

    naiss = pd.to_datetime(d["dateNaissance"], errors="coerce")
    emb = pd.to_datetime(d["dateEmbauche"], errors="coerce")
    date_cin = pd.to_datetime(d["dateCin"], errors="coerce")

    f = pd.DataFrame(index=d.index)

    age = (emb - naiss).dt.days / 365.25
    f["age_hors_plage"] = ((age < 18) | (age > 65)).astype(int)
    f["date_naissance_manquante"] = naiss.isna().astype(int)

    cin_vide = d["cin"].map(_vide)
    f["cin_manquant"] = cin_vide.astype(int)
    f["cin_invalide"] = ((~cin_vide) & (~d["cin"].map(_cin_valide))).astype(int)
    f["cin_duplique"] = pd.to_numeric(d["cinDuplique"].map(lambda v: 1 if v in (True, 1, "1", "True", "true") else 0),
                                      errors="coerce").fillna(0).astype(int)
    f["cin_avant_majorite"] = (date_cin < (naiss + pd.DateOffset(years=18))).astype(int)

    f["cnss_manquant"] = d["numCnss"].map(_vide).astype(int)

    email_vide = d["email"].map(_vide)
    f["email_manquant"] = email_vide.astype(int)
    f["email_invalide"] = ((~email_vide) & (~d["email"].map(_email_valide))).astype(int)

    port_vide = d["telPortable"].map(_vide)
    fixe_vide = d["telFixe"].map(_vide)
    f["tel_manquant"] = (port_vide & fixe_vide).astype(int)
    f["tel_invalide"] = ((~port_vide) & (~d["telPortable"].map(_tel_valide))).astype(int)

    f["adresse_manquante"] = d["adresse"].map(_vide).astype(int)
    f["service_manquant"] = d["matSer"].map(_vide).astype(int)
    f["qualification_manquante"] = d["codQual"].map(_vide).astype(int)
    f["categ_manquante"] = d["categ"].map(_vide).astype(int)

    declare = pd.to_numeric(d["nombreEnfants"], errors="coerce").fillna(0)
    reels = pd.to_numeric(d["nbEnfantsReels"], errors="coerce").fillna(0)
    f["ecart_enfants"] = (declare - reels).abs().clip(upper=5)

    manquants = pd.concat([d[c].map(_vide) for c in CHAMPS_DOSSIER], axis=1).sum(axis=1)
    f["nb_champs_manquants"] = manquants.astype(int)

    return f[FEATURES]
