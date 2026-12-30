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
    J --> B[(PostgreSQL)]
    L[Autres logiciels] --> K[[Kafka]]
    K <--> J
```

**L'IA ne calcule rien.** Elle comprend la question, choisit un outil et explique le résultat. Les règles et les montants sont vérifiés en Java, par du code testé. L'interface affiche aussi le résultat brut du service Java, pour pouvoir vérifier la réponse de l'IA.

## Lancer le projet

Il faut seulement [Docker Desktop](https://www.docker.com/products/docker-desktop/), et quelques Go d'espace libre pour les images et le modèle.

```bash
docker compose up --build
```

Ouvrir ensuite http://localhost:4200. Les factures s'affichent dès que la base et Kafka sont prêts. L'agent IA, lui, attend le téléchargement du modèle, qui peut être long la première fois.

Pour utiliser un autre modèle Ollama compatible avec les outils, créer un fichier `.env` contenant par exemple `MODELE=qwen3:4b`.

Les factures sont enregistrées dans PostgreSQL : elles restent après `docker compose down`. Pour tout effacer, y compris le modèle d'IA téléchargé : `docker compose down -v`.

Le mot de passe de la base est `local` par défaut, car elle n'est accessible que depuis les conteneurs. Pour le changer, ajouter `MOT_DE_PASSE_BASE=...` dans le fichier `.env` avant le premier lancement.

## API du service Java

| Méthode | Adresse | Rôle |
|---|---|---|
| GET | `/api/factures` | Lister les factures |
| GET | `/api/factures/{numero}` | Lire une facture |
| GET | `/api/factures/{numero}/controle` | Contrôler une facture |
| POST | `/api/factures` | Ajouter une facture |

Exemple d'ajout, avec une facture dont le total TTC est faux :

```bash
curl -X POST -H "Content-Type: application/json" --data "@docs/exemple-facture.json" http://localhost:8080/api/factures
```

## Recevoir des factures avec Kafka

D'autres logiciels peuvent déposer leurs factures dans Kafka, sans attendre la réponse du service Java.

| File (topic) | Contenu |
|---|---|
| `factures-recues` | Les factures à traiter, en JSON |
| `factures-controlees` | Le résultat du contrôle de chaque facture |
| `factures-en-erreur` | Les messages impossibles à traiter |

Avec le projet lancé et l'interface ouverte, envoyer une facture :

```bash
docker compose exec -T kafka /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server kafka:9092 --topic factures-recues < "docs/facture-kafka.json"
```

Elle apparaît dans l'interface en quelques secondes. Pour voir les résultats publiés (`Ctrl + C` pour arrêter) :

```bash
docker compose exec kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server kafka:9092 --topic factures-controlees --from-beginning
```

- **Un message reçu deux fois** ne crée pas de doublon : le numéro de facture est unique.
- **Une panne passagère** ne perd pas la facture : le service réessaie 5 fois avant de la mettre de côté.
- **Un message illisible** est mis de côté dans `factures-en-erreur` et ne bloque pas les suivants.

## Base de données

- **Flyway** crée les tables et ajoute les exemples, avec des scripts SQL numérotés (`db/migration`).
- **Spring Data JPA** lit et enregistre les factures.
- Les montants sont gardés exactement comme ils sont reçus, sans arrondi : une erreur de facture ne doit pas disparaître à l'enregistrement.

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

Les tests de la base et des messages utilisent un vrai PostgreSQL et un vrai Kafka, lancés par Testcontainers. Ils sont ignorés si Docker n'est pas démarré.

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
- Les exemples sont fictifs. Une facture enregistrée ne peut pas encore être modifiée ni supprimée.
- Les messages Kafka sont effacés par `docker compose down`. Les factures déjà enregistrées, elles, restent dans PostgreSQL.
- Un petit modèle peut mal formuler une réponse : le résultat du service Java fait foi.

## Versions

- [x] Version 1 : service Java et agent IA
- [x] Version 2 : interface Angular et tests automatiques
- [x] Version 3 : PostgreSQL, pour conserver les factures
- [x] Version 4 : Kafka, pour contrôler les factures dès leur arrivée
- [ ] Version 5 : Jenkins et Kubernetes
