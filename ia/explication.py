"""
explication.py - Explique chaque prediction : quelle variable pousse vers le rejet ?

La contribution d'une variable est exprimee en log-odds (echelle de la regression logistique) :
  > 0  : cette variable augmente le risque de rejet
  < 0  : elle le diminue
Somme des contributions + constante = log-odds du risque (exactement, pour les deux modeles).
"""
import numpy as np
import pandas as pd
from sklearn.pipeline import Pipeline

from features import MESSAGES

SEUIL_CONTRIBUTION = 0.20   # en dessous, la variable n'est pas citee comme raison


def contributions(modele, X: pd.DataFrame) -> pd.DataFrame:
    if isinstance(modele, Pipeline):                      # regression logistique
        Xs = modele.named_steps["sc"].transform(modele.named_steps["imp"].transform(X))
        c = Xs * modele.named_steps["clf"].coef_[0]
    else:                                                 # LightGBM : contributions natives (type SHAP)
        c = modele.predict(X, pred_contrib=True)[:, :-1]
    return pd.DataFrame(np.asarray(c), columns=X.columns, index=X.index)


def raisons(contrib_ligne: pd.Series, valeurs_ligne: pd.Series, maximum: int = 4):
    """Messages des variables qui poussent vers le rejet, de la plus forte a la plus faible."""
    out = []
    for nom, c in contrib_ligne.sort_values(ascending=False).items():
        if c < SEUIL_CONTRIBUTION or len(out) >= maximum:
            break
        if valeurs_ligne[nom] > 0 and nom in MESSAGES:
            out.append(MESSAGES[nom])
    return out
