"""Les outils que l'agent peut utiliser. Chacun appelle l'API Java."""
import os
from urllib.parse import quote

import requests

FACTURES_URL = os.getenv("FACTURES_URL", "http://localhost:8080")


def _get(chemin):
    try:
        reponse = requests.get(f"{FACTURES_URL}/api/factures{chemin}", timeout=10)
        if reponse.status_code == 404:
            return {"erreur": "Cette facture n'existe pas."}
        reponse.raise_for_status()
        return reponse.json()
    except (requests.RequestException, ValueError):
        return {"erreur": "Le service des factures ne répond pas."}


def lister_factures():
    factures = _get("")
    if isinstance(factures, dict):  # une erreur
        return factures
    return [
        {"numero": f["numero"], "client": f["client"], "totalTtc": f["totalTtc"]}
        for f in factures
    ]


def lire_facture(numero):
    return _get("/" + quote(str(numero).strip(), safe=""))


def controler_facture(numero):
    return _get("/" + quote(str(numero).strip(), safe="") + "/controle")


FONCTIONS = {
    "lister_factures": lister_factures,
    "lire_facture": lire_facture,
    "controler_facture": controler_facture,
}


def _description(nom, texte, avec_numero=True):
    proprietes = {}
    if avec_numero:
        proprietes["numero"] = {
            "type": "string",
            "description": "Numéro de la facture, par exemple F-2026-001",
        }
    return {
        "type": "function",
        "function": {
            "name": nom,
            "description": texte,
            "parameters": {
                "type": "object",
                "properties": proprietes,
                "required": list(proprietes),
            },
        },
    }


# Ce que le modèle voit : il choisit un outil d'après ces descriptions.
DESCRIPTIONS = [
    _description("lister_factures", "Donne la liste de toutes les factures.", avec_numero=False),
    _description("lire_facture", "Donne le contenu détaillé d'une facture."),
    _description(
        "controler_facture",
        "Vérifie si une facture est conforme et donne ses anomalies avec les valeurs attendues.",
    ),
]


def executer(nom, arguments):
    """Exécute un outil. Une erreur est renvoyée au modèle pour qu'il puisse se corriger."""
    fonction = FONCTIONS.get(nom)
    if fonction is None:
        return {"erreur": f"L'outil {nom} n'existe pas."}
    try:
        return fonction(**(arguments or {}))
    except TypeError:
        return {"erreur": f"Mauvais arguments pour l'outil {nom}."}
