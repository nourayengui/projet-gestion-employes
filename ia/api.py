"""
api.py - Service IA (FastAPI) appele par Spring Boot.

Lancement :   uvicorn api:app --host 127.0.0.1 --port 8000
Documentation interactive automatique : http://127.0.0.1:8000/docs

Endpoints
  GET  /sante          -> l'API et le modele sont-ils prets ?
  POST /predict        -> un dossier  -> recommandation + probabilite + raisons
  POST /predict/lot    -> plusieurs dossiers (utilise par le tableau de bord)

L'API n'a PAS acces a la base : Spring envoie les donnees du dossier (JSON).
Elle n'ecoute que sur 127.0.0.1 : elle n'est pas exposee au reseau.
"""
from contextlib import asynccontextmanager
from pathlib import Path
from typing import List, Optional

import joblib
import pandas as pd
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, ConfigDict

from explication import contributions, raisons
from features import construire_features

CHEMIN_MODELE = Path(__file__).resolve().parent / "modele" / "modele_rejet.joblib"
ETAT = {}


@asynccontextmanager
async def lifespan(app: FastAPI):
    if CHEMIN_MODELE.exists():
        ETAT["modele"] = joblib.load(CHEMIN_MODELE)
    yield


app = FastAPI(title="IA - Aide a la validation des dossiers employes", version="1.0", lifespan=lifespan)


# ---------------------------------------------------------------- schemas (noms = champs Java)
class Dossier(BaseModel):
    model_config = ConfigDict(extra="ignore")

    matEmp: Optional[str] = None
    matSer: Optional[str] = None
    codQual: Optional[str] = None
    categ: Optional[str] = None
    dateNaissance: Optional[str] = None      # "YYYY-MM-DD"
    lieuNaissance: Optional[str] = None
    adresse: Optional[str] = None
    cin: Optional[str] = None
    dateCin: Optional[str] = None
    nationalite: Optional[str] = None
    nombreEnfants: Optional[int] = None
    numCnss: Optional[str] = None
    dateEmbauche: Optional[str] = None
    email: Optional[str] = None
    telFixe: Optional[str] = None
    telPortable: Optional[str] = None
    ville: Optional[str] = None
    codePostal: Optional[str] = None
    nbEnfantsReels: int = 0                  # calcule par Spring (lignes de ENFANT_UNITE)
    cinDuplique: bool = False                # calcule par Spring (CIN deja utilise ailleurs)


class Lot(BaseModel):
    dossiers: List[Dossier]


class Resultat(BaseModel):
    matEmp: Optional[str]
    decision: str                # "VALIDER" ou "REJETER"
    recommandation: str          # texte pret a afficher
    probabiliteRejet: float      # 0..1
    niveauRisque: str            # FAIBLE / MOYEN / ELEVE
    raisons: List[str]
    versionModele: str


# ---------------------------------------------------------------- logique
def _modele():
    if "modele" not in ETAT:
        raise HTTPException(status_code=503,
                            detail="Modele absent. Lancez d'abord : python entrainer.py")
    return ETAT["modele"]


def _predire(dossiers: List[Dossier]) -> List[Resultat]:
    if not dossiers:
        return []
    bundle = _modele()
    model, seuil = bundle["model"], bundle["seuil"]

    df = pd.DataFrame([d.model_dump() for d in dossiers])
    X = construire_features(df)
    proba = model.predict_proba(X)[:, 1]
    contrib = contributions(model, X)

    resultats = []
    for i, d in enumerate(dossiers):
        p = float(proba[i])
        liste = raisons(contrib.iloc[i], X.iloc[i])

        if p >= seuil:
            decision, niveau, reco = "REJETER", "ELEVE", "Rejet conseille"
        elif p >= seuil / 2:
            decision, niveau, reco = "VALIDER", "MOYEN", "A verifier avant validation"
        else:
            decision, niveau, reco = "VALIDER", "FAIBLE", "Validation conseillee"

        if decision == "VALIDER" and not liste:
            liste = ["Dossier complet et coherent : aucune anomalie detectee"]
        elif decision == "VALIDER":
            liste = ["Point d'attention : " + r for r in liste]

        resultats.append(Resultat(matEmp=d.matEmp, decision=decision, recommandation=reco,
                                  probabiliteRejet=round(p, 4), niveauRisque=niveau,
                                  raisons=liste, versionModele=bundle["version"]))
    return resultats


# ---------------------------------------------------------------- endpoints
@app.get("/sante")
def sante():
    if "modele" not in ETAT:
        return {"statut": "modele_absent", "detail": "Lancez : python entrainer.py"}
    b = ETAT["modele"]
    return {"statut": "ok", "version": b["version"], "algorithme": b.get("algorithme"),
            "seuil": b["seuil"], "metriques": b["metriques"]}


@app.post("/predict", response_model=Resultat)
def predict(dossier: Dossier):
    return _predire([dossier])[0]


@app.post("/predict/lot", response_model=List[Resultat])
def predict_lot(lot: Lot):
    return _predire(lot.dossiers)
