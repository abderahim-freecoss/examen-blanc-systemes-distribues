# Examen blanc de systèmes distribués

Projet ENSET Mohammedia de gestion des clients, du catalogue et des commandes. L’architecture reprend le découpage Spring Cloud d’eBank et l’organisation Axon en commandes, événements et projections.

- [Historique des commits](https://github.com/abderahim-freecoss/examen-blanc-systemes-distribues/commits/main/)

## Démarrer avec Docker

Avec Docker Desktop ou Docker Engine et le plugin Compose, à la racine du dépôt :

    docker compose up -d --build
    docker compose ps

Ouvrir [l’application React](http://localhost:3000) puis se connecter avec le compte local « demo » et le mot de passe « demo-orders-local ». Créer un client, une catégorie et un produit disponible avant de créer une commande. Le tableau Statistiques affiche les fenêtres contenant des créations de commandes.

| Point d’entrée local | Adresse |
| --- | --- |
| Interface React | http://localhost:3000 |
| Gateway REST | http://localhost:8080 |
| Keycloak | http://localhost:8180 |
| Console Axon Server | http://localhost:8024 |

Les identifiants du royaume importé et les mots de passe par défaut de Compose sont des valeurs de démonstration. Le gateway vérifie la signature, l’émetteur et l’audience du JWT. Les ports des microservices métier, de Kafka et de MySQL restent sur le réseau Docker.

## Routes principales

| Route | Méthodes |
| --- | --- |
| /customers | GET, POST |
| /customers/{id} | GET |
| /categories | GET, POST |
| /categories/{id} | GET |
| /products | GET, POST |
| /products/{id} | GET |
| /orders | GET, POST |
| /orders/{id} | GET |
| /orders/{id}/status | PUT |
| /analytics/orders | GET |

Les créations renvoient l’identifiant après acceptation par le côté commande. Les lectures passent par des projections et peuvent refléter la modification avec un bref délai. Le prix est lu dans le catalogue et figé dans la ligne. La remise est un pourcentage, le total est en MAD et chaque ligne est arrondie à deux décimales.

## Vérifier et compiler

    powershell -ExecutionPolicy Bypass -File scripts/smoke.ps1
    mvn -B package
    cd frontend
    npm ci
    npm run build

Le scénario PowerShell crée ses propres données et vérifie le refus d’un appel anonyme, la projection des entités, le total d’une commande et sa présence dans une fenêtre Kafka.

Pour arrêter la démonstration en conservant les données :

    docker compose down

## Périmètre

Les lectures et les écritures sont séparées dans le code de chaque service métier et déployées dans son même conteneur. Le stock est contrôlé à la création de la commande. La réservation de stock et sa décrémentation relèvent d’un flux interservices supplémentaire. L’analytics de démonstration tourne sur une instance et conserve une heure de fenêtres.
