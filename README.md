# Facture IA

[![Tests](https://github.com/oumaimamajdoub/facture-ia/actions/workflows/tests.yml/badge.svg)](https://github.com/oumaimamajdoub/facture-ia/actions/workflows/tests.yml)

Un agent IA qui contrôle des factures et explique leurs erreurs en français.

![La liste des factures et le détail d'une facture à corriger](docs/capture.png)

> « Vérifie la facture F-2026-002 »
>
> L'agent appelle le service Java, qui trouve trois anomalies : le SIREN du client est absent, la TVA est de 180 € au lieu de 200 €, et le total TTC est donc faux.

## Pourquoi ce projet

En France, la facturation électronique entre entreprises se met en place depuis le 1er septembre 2026. De nouvelles mentions deviennent obligatoires, comme le SIREN du client et la catégorie de l'opération. Ce projet montre comment un agent IA peut aider à comprendre les erreurs d'une facture.

## Architecture

```mermaid
flowchart LR
    U[Utilisateur] --> W[Interface web<br>Angular / nginx]
    W --> J
    W --> A[Agent IA<br>Python / Flask]
    A <--> O[Modèle de langage<br>Ollama]
    A --> J[Service factures<br>Java / Spring Boot]
```

**L'IA ne calcule rien.** Elle comprend la question, choisit un outil et explique le résultat. Les règles et les montants sont vérifiés en Java, par du code testé. L'interface affiche aussi le résultat brut du service Java, pour pouvoir vérifier la réponse de l'IA.

## Lancer le projet

Il faut seulement [Docker Desktop](https://www.docker.com/products/docker-desktop/), et quelques Go d'espace libre pour les images et le modèle.

```bash
docker compose up --build
```

Ouvrir ensuite http://localhost:4200. Les factures s'affichent tout de suite. L'agent IA, lui, attend le téléchargement du modèle, qui peut être long la première fois.

Pour utiliser un autre modèle Ollama compatible avec les outils, créer un fichier `.env` contenant par exemple `MODELE=qwen3:4b`.

## API du service Java

| Méthode | Adresse | Rôle |
|---|---|---|
| GET | `/api/factures` | Lister les factures |
| GET | `/api/factures/{numero}` | Lire une facture |
| GET | `/api/factures/{numero}/controle` | Contrôler une facture |
| POST | `/api/factures` | Ajouter une facture |

## Contrôles effectués

- Mentions : date, vendeur, client, adresse du client, catégorie de l'opération
- SIREN : 9 chiffres et clé de contrôle
- TVA : taux existant, montant calculé taux par taux
- Totaux HT, TVA et TTC

## Tests

GitHub Actions lance les tests Java, Python et Angular à chaque envoi de code. Pour les lancer soi-même :

```bash
cd service-factures && mvn test
cd agent-ia && pip install -r requirements-dev.txt && python -m pytest
cd interface-web && npm ci && npm test -- --watch=false
```

## Développer l'interface

Avec le service Java sur le port 8080 et l'agent sur le port 8000 :

```bash
cd interface-web
npm ci
npm start
```

## Limites

- Projet de démonstration : les contrôles ne couvrent pas toutes les règles légales.
- Les factures sont en JSON. Les formats officiels (Factur-X, UBL, CII) ne sont pas encore lus.
- Les données sont gardées en mémoire et les exemples sont fictifs.
- Un petit modèle peut mal formuler une réponse : le résultat du service Java fait foi.

## Versions

- [x] Version 1 : service Java et agent IA
- [x] Version 2 : interface Angular et tests automatiques
- [ ] Version 3 : PostgreSQL, pour conserver les factures
- [ ] Version 4 : Kafka, pour contrôler les factures dès leur arrivée
- [ ] Version 5 : Jenkins et Kubernetes
