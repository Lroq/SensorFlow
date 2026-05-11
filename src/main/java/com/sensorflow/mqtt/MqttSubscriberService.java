package com.sensorflow.mqtt;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sensorflow.dto.MqttPayloadDTO;
import com.sensorflow.service.SensorReadingService;
import com.sensorflow.service.AlertService;
import org.eclipse.paho.client.mqttv3.*;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

/**
 * MqttSubscriberService gère la connexion au broker MQTT et le traitement
 * des messages entrants des capteurs IoT.
 *
 * Chaque message reçu sur le topic "sensors/+/data" est :
 * 1. Désérialisé depuis le format JSON
 * 2. Persisté en base via SensorReadingService
 * 3. Analysé pour déclenchement d'alertes via AlertService
 */
@Service
public class MqttSubscriberService implements MqttCallback {

    private static final Logger logger = LoggerFactory.getLogger(MqttSubscriberService.class);

    // Topic pattern : sensors/{deviceId}/data
    private static final String TOPIC_PATTERN = "sensors/+/data";

    @Value("${mqtt.broker.url}")
    private String brokerUrl;

    @Value("${mqtt.client.id}")
    private String clientId;

    @Value("${mqtt.username:}")
    private String username;

    @Value("${mqtt.password:}")
    private String password;

    @Autowired
    private SensorReadingService readingService;

    @Autowired
    private AlertService alertService;

    private MqttClient mqttClient;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * Initialise la connexion au broker MQTT au démarrage de l'application.
     * Configure le QoS à 1 (at least once) pour garantir la réception des données critiques.
     */
    @PostConstruct
    public void connect() {
        try {
            mqttClient = new MqttClient(brokerUrl, clientId, new MemoryPersistence());
            mqttClient.setCallback(this);

            MqttConnectOptions options = new MqttConnectOptions();
            options.setCleanSession(true);
            options.setAutomaticReconnect(true);
            options.setConnectionTimeout(30);
            options.setKeepAliveInterval(60);

            if (!username.isEmpty()) {
                options.setUserName(username);
                options.setPassword(password.toCharArray());
            }

            mqttClient.connect(options);
            // QoS 1 : garantit la livraison au moins une fois
            mqttClient.subscribe(TOPIC_PATTERN, 1);

            logger.info("Connecté au broker MQTT : {} | Abonné à : {}", brokerUrl, TOPIC_PATTERN);

        } catch (MqttException e) {
            logger.error("Erreur de connexion MQTT : {}", e.getMessage(), e);
        }
    }

    /**
     * Traitement d'un message MQTT reçu.
     * Le topic suit le pattern : sensors/{deviceId}/data
     * Le payload est un JSON avec les champs : value, unit, timestamp
     */
    @Override
    public void messageArrived(String topic, MqttMessage message) {
        try {
            String payload = new String(message.getPayload());
            // Extraction du deviceId depuis le topic (ex: "sensors/esp32-001/data" -> "esp32-001")
            String deviceId = topic.split("/")[1];

            logger.debug("Message reçu de {} : {}", deviceId, payload);

            MqttPayloadDTO dto = objectMapper.readValue(payload, MqttPayloadDTO.class);
            dto.setDeviceId(deviceId);

            // Persistance de la mesure
            readingService.saveReading(dto);

            // Analyse et déclenchement d'alertes si seuils dépassés
            alertService.checkThresholds(dto);

        } catch (Exception e) {
            logger.error("Erreur lors du traitement du message MQTT sur {} : {}", topic, e.getMessage());
        }
    }

    @Override
    public void connectionLost(Throwable cause) {
        logger.warn("Connexion MQTT perdue : {}. Reconnexion automatique en cours...", cause.getMessage());
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken token) {
        // Non utilisé en mode subscriber pur
    }

    /**
     * Fermeture propre de la connexion MQTT à l'arrêt de l'application.
     */
    @PreDestroy
    public void disconnect() {
        try {
            if (mqttClient != null && mqttClient.isConnected()) {
                mqttClient.disconnect();
                logger.info("Déconnexion MQTT propre effectuée.");
            }
        } catch (MqttException e) {
            logger.error("Erreur lors de la déconnexion MQTT : {}", e.getMessage());
        }
    }
}
