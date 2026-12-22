"""La boucle de l'agent : le modèle choisit un outil, on l'exécute, il lit le résultat."""
import json
import os

import requests

import outils

OLLAMA_URL = os.getenv("OLLAMA_URL", "http://localhost:11434")
MODELE = os.getenv("MODELE", "qwen2.5:3b")
MAX_ETAPES = 5  # évite une boucle infinie

CONSIGNES = """Tu es un assistant qui aide à contrôler des factures. Réponds en français, simplement.
Règles :
- Pour toute question sur une facture, utilise un outil. N'invente jamais une facture, un montant ou une anomalie.
- Ne fais aucun calcul toi-même : reprends les valeurs données par les outils.
- Pour savoir si une facture est conforme, utilise controler_facture.
- Cite toutes les anomalies trouvées, puis dis quoi corriger.
- Si un outil renvoie une erreur, dis-le clairement."""


class IaIndisponible(Exception):
    """Ollama est arrêté, trop lent, ou le modèle n'est pas téléchargé."""


def _appeler_modele(messages):
    try:
        reponse = requests.post(
            f"{OLLAMA_URL}/api/chat",
            json={
                "model": MODELE,
                "messages": messages,
                "tools": outils.DESCRIPTIONS,
                "stream": False,
                "options": {"temperature": 0},
            },
            timeout=180,
        )
        reponse.raise_for_status()
        return reponse.json()["message"]
    except (requests.RequestException, ValueError, KeyError) as erreur:
        raise IaIndisponible(str(erreur)) from erreur


def repondre(question):
    """Renvoie la réponse et la trace des outils utilisés, pour pouvoir la vérifier."""
    messages = [
        {"role": "system", "content": CONSIGNES},
        {"role": "user", "content": question},
    ]
    trace = []

    for _ in range(MAX_ETAPES):
        message = _appeler_modele(messages)
        messages.append(message)
        appels = message.get("tool_calls") or []

        if not appels:
            return {"reponse": message.get("content", ""), "outils": trace}

        for appel in appels:
            nom = appel["function"]["name"]
            arguments = appel["function"].get("arguments") or {}
            resultat = outils.executer(nom, arguments)
            trace.append({"outil": nom, "arguments": arguments, "resultat": resultat})
            messages.append({
                "role": "tool",
                "tool_name": nom,
                "content": json.dumps(resultat, ensure_ascii=False),
            })

    return {
        "reponse": "Je n'ai pas réussi à terminer. Reformule ta question en citant un numéro de facture.",
        "outils": trace,
    }
