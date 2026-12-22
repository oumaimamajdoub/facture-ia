from flask import Flask, jsonify, render_template, request

import agent

app = Flask(__name__)
app.json.ensure_ascii = False


@app.get("/")
def accueil():
    return render_template("index.html")


@app.get("/sante")
def sante():
    return jsonify(statut="ok")


@app.post("/api/question")
def question():
    donnees = request.get_json(silent=True)
    texte = donnees.get("question") if isinstance(donnees, dict) else None
    if not isinstance(texte, str) or not texte.strip():
        return jsonify(erreur="Écris une question."), 400
    if len(texte) > 1000:
        return jsonify(erreur="Question trop longue (1000 caractères maximum)."), 400
    try:
        return jsonify(agent.repondre(texte.strip()))
    except agent.IaIndisponible as erreur:
        app.logger.warning("IA indisponible : %s", erreur)
        return jsonify(erreur="L'IA ne répond pas. Vérifie qu'Ollama est lancé et que le modèle est téléchargé."), 503


if __name__ == "__main__":
    app.run(port=8000)
