# SensorFlow 🌡️

Plateforme de monitoring IoT en temps réel — Spring Boot + MQTT + PostgreSQL + Docker

## Concept

SensorFlow est un backend Java permettant de collecter, stocker et analyser les données de capteurs IoT (température, humidité, CO2, pression) en temps réel via le protocole **MQTT**. Les données sont exposées via une **API REST sécurisée par JWT** et visualisées dans un dashboard **Grafana**.

## Architecture

```
[Capteurs IoT (ESP32/Raspberry Pi)]
          │ MQTT (topic: sensors/{deviceId}/data)
          ▼
[Broker Mosquitto :1883]
          │
          ▼
[Backend Spring Boot :8080]
    ├── MqttSubscriberService  → écoute les topics MQTT
    ├── SensorReadingService   → persistance PostgreSQL
    ├── AlertService           → détection de seuils
    └── REST API               → exposition des données
          │
          ▼
[PostgreSQL :5432]  ←──→  [Grafana :3000]
```

## Stack technique

| Composant | Technologie |
|-----------|-------------|
| Backend | Java 21 + Spring Boot 3.2 |
| Protocol IoT | MQTT (Eclipse Paho) |
| Broker MQTT | Eclipse Mosquitto 2.0 |
| Base de données | PostgreSQL 16 |
| Sécurité | Spring Security + JWT (JJWT) |
| Monitoring | Spring Actuator + Grafana |
| Conteneurisation | Docker + Docker Compose |
| CI/CD | GitHub Actions |
| Tests | JUnit 5 + Mockito |

## Endpoints API REST

### Capteurs
| Méthode | Route | Description |
|---------|-------|-------------|
| GET | `/api/sensors` | Liste tous les capteurs |
| GET | `/api/sensors/{deviceId}` | Détail d'un capteur |
| POST | `/api/sensors` | Enregistre un capteur |
| GET | `/api/sensors/{deviceId}/readings` | Dernières mesures |
| GET | `/api/sensors/{deviceId}/readings/range` | Mesures sur plage de temps |
| GET | `/api/sensors/{deviceId}/average?minutes=10` | Moyenne sur N minutes |

### Alertes
| Méthode | Route | Description |
|---------|-------|-------------|
| GET | `/api/alerts` | Toutes les alertes |
| GET | `/api/alerts/active` | Alertes non résolues |
| PATCH | `/api/alerts/{id}/resolve` | Résoudre une alerte |

## Format MQTT

Les capteurs publient sur le topic `sensors/{deviceId}/data` au format JSON :

```json
{
  "value": 23.5,
  "unit": "°C",
  "timestamp": "2025-10-01T14:30:00"
}
```

## MQTT Message Format (English example)

Each sensor publishes its readings to the topic `sensors/{deviceId}/data`, where the device identifier is carried by the topic itself rather than by the JSON payload. This choice keeps the payload minimal — timestamp, metric, type and value — and lets the broker's access-control rules restrict a given device to its own topic branch. The backend subscribes with a wildcard (`sensors/+/data`), extracts the `deviceId` from the topic name, and attaches it to the `SensorReading` entity before it is persisted. Placing the identifier in the topic was decided while writing this section of the README, before `MqttSubscriberService` existed. Changing it at that stage cost nothing; changing it once the broker ACLs and the persistence layer had been written would have meant touching both.

## Seuils d'alerte configurés

| Unité | WARNING | CRITICAL |
|-------|---------|----------|
| °C (Température) | 30°C | 40°C |
| % (Humidité) | 80% | 95% |
| ppm (CO2) | 1000 ppm | 2000 ppm |
| hPa (Pression) | 1050 hPa | 1080 hPa |

## Lancement rapide

```bash
# 1. Copier le fichier d'environnement
cp .env.example .env
# Remplir DB_USER, DB_PASSWORD, JWT_SECRET, GRAFANA_PASSWORD

# 2. Démarrer tous les services
docker compose up -d

# 3. Vérifier la santé de l'API
curl http://localhost:8080/actuator/health

# 4. Dashboard Grafana
open http://localhost:3000
```

## Tests

```bash
mvn test
# Rapport de couverture : target/site/jacoco/index.html
```

## CI/CD

Le pipeline GitHub Actions comprend 3 jobs séquentiels :
1. **ci** : build Maven + tests unitaires sur Ubuntu
2. **build-docker** : construction de l'image Docker
3. **deploy** : déploiement SSH sur le serveur de production (branche `main` uniquement)

Les secrets de déploiement (`SERVER_HOST`, `SERVER_USER`, `SERVER_SSH_KEY`, `JWT_SECRET`) sont stockés dans les GitHub Secrets.

## Structure du projet

```
sensorflow/
├── src/main/java/com/sensorflow/
│   ├── controller/          # Contrôleurs REST (SensorController, AlertController)
│   ├── service/             # Logique métier (SensorReadingService, AlertService)
│   ├── mqtt/                # Abonné MQTT (MqttSubscriberService)
│   ├── model/               # Entités JPA (Sensor, SensorReading, Alert)
│   ├── repository/          # Repositories Spring Data
│   ├── security/            # JWT (JwtTokenProvider)
│   └── dto/                 # DTOs (MqttPayloadDTO)
├── src/test/                # Tests unitaires JUnit 5 + Mockito
├── .github/workflows/       # Pipeline CI/CD GitHub Actions
├── Dockerfile               # Build multi-stage Java
├── docker-compose.yml       # Orchestration (backend, postgres, mqtt, grafana)
└── pom.xml
```
