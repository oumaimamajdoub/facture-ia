"""Tests sans Ollama ni service Java : on simule leurs réponses."""
import json

import pytest

import agent
import outils
from app import app

CONTROLE = {
    "numero": "F-2026-002",
    "conforme": False,
    "anomalies": [{"code": "TOTAL_TVA_FAUX", "message": "TVA fausse", "valeurAttendue": "200.00"}],
}


def appel(nom, **arguments):
    return {"role": "assistant", "content": "", "tool_calls": [{"function": {"name": nom, "arguments": arguments}}]}


@pytest.fixture
def modele(monkeypatch):
    """Fait répondre un faux modèle avec une liste de messages préparés."""
    recus = []

    def preparer(*reponses):
        suite = iter(reponses)

        def faux(messages):
            recus.append(list(messages))
            return next(suite)

        monkeypatch.setattr(agent, "_appeler_modele", faux)
        return recus

    return preparer


def test_agent_utilise_un_outil_puis_repond(modele, monkeypatch):
    monkeypatch.setattr(outils, "_get", lambda chemin: CONTROLE)
    recus = modele(
        appel("controler_facture", numero="F-2026-002"),
        {"role": "assistant", "content": "La TVA devrait être de 200.00 €."},
    )

    resultat = agent.repondre("Vérifie la facture F-2026-002")

    assert resultat["reponse"] == "La TVA devrait être de 200.00 €."
    assert resultat["outils"][0]["resultat"] == CONTROLE
    dernier = recus[1][-1]  # le modèle a bien reçu le résultat Java
    assert dernier["role"] == "tool" and json.loads(dernier["content"]) == CONTROLE


def test_agent_s_arrete_s_il_tourne_en_boucle(modele, monkeypatch):
    monkeypatch.setattr(outils, "_get", lambda chemin: [])
    modele(*[appel("lister_factures")] * agent.MAX_ETAPES)
    assert len(agent.repondre("?")["outils"]) == agent.MAX_ETAPES


def test_outil_inconnu_ou_mauvais_arguments():
    assert "erreur" in outils.executer("supprimer_tout", {})
    assert "erreur" in outils.executer("lire_facture", {"mauvais": 1})


def test_numero_est_protege_dans_l_adresse(monkeypatch):
    monkeypatch.setattr(outils, "_get", lambda chemin: chemin)
    assert outils.lire_facture("../admin") == "/..%2Fadmin"


@pytest.mark.parametrize("corps", [{}, {"question": "  "}, {"question": 3}, [], {"question": "a" * 1001}])
def test_question_invalide(corps):
    assert app.test_client().post("/api/question", json=corps).status_code == 400


def test_ollama_arrete_donne_un_message_clair(monkeypatch):
    monkeypatch.setattr(agent, "OLLAMA_URL", "http://127.0.0.1:9")
    reponse = app.test_client().post("/api/question", json={"question": "Bonjour"})
    assert reponse.status_code == 503
    assert "Ollama" in reponse.get_json()["erreur"]
