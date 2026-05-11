package com.sensorflow.service;

import com.sensorflow.dto.MqttPayloadDTO;
import com.sensorflow.model.Alert;
import com.sensorflow.repository.AlertRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AlertService analyse chaque mesure reçue et déclenche des alertes
 * si les valeurs dépassent les seuils définis par type de capteur.
 *
 * Architecture de seuils :
 * - Chaque type de capteur dispose de seuils WARNING et CRITICAL
 * - Une alerte n'est déclenchée qu'une seule fois tant qu'elle n'est pas résolue
 *   (évite le spam d'alertes sur des mesures consécutives hors seuil)
 */
@Service
public class AlertService {

    private static final Logger logger = LoggerFactory.getLogger(AlertService.class);

    // Seuils par unité de mesure : [warning, critical]
    private static final Map<String, double[]> THRESHOLDS = new HashMap<>();

    static {
        THRESHOLDS.put("°C",   new double[]{30.0, 40.0});   // Température
        THRESHOLDS.put("%",    new double[]{80.0, 95.0});    // Humidité
        THRESHOLDS.put("ppm",  new double[]{1000.0, 2000.0}); // CO2
        THRESHOLDS.put("hPa",  new double[]{1050.0, 1080.0}); // Pression
    }

    @Autowired
    private AlertRepository alertRepository;

    /**
     * Vérifie si la mesure dépasse un seuil et déclenche une alerte si nécessaire.
     * Implémente une logique d'anti-spam : pas de doublon si une alerte non résolue existe déjà.
     */
    public void checkThresholds(MqttPayloadDTO dto) {
        if (dto.getUnit() == null || !THRESHOLDS.containsKey(dto.getUnit())) return;

        double[] thresholds = THRESHOLDS.get(dto.getUnit());
        double value = dto.getValue();
        String deviceId = dto.getDeviceId();

        Alert.AlertSeverity severity = null;
        String message = null;

        if (value >= thresholds[1]) {
            severity = Alert.AlertSeverity.CRITICAL;
            message = String.format("Valeur critique détectée : %.2f %s (seuil : %.1f)",
                value, dto.getUnit(), thresholds[1]);
        } else if (value >= thresholds[0]) {
            severity = Alert.AlertSeverity.WARNING;
            message = String.format("Valeur anormale détectée : %.2f %s (seuil : %.1f)",
                value, dto.getUnit(), thresholds[0]);
        }

        if (severity != null) {
            // Anti-spam : vérification d'une alerte non résolue existante
            boolean alreadyOpen = alertRepository
                .existsByDeviceIdAndSeverityAndResolvedFalse(deviceId, severity);

            if (!alreadyOpen) {
                Alert alert = new Alert(deviceId, severity, message);
                alertRepository.save(alert);
                logger.warn("ALERTE {} - Device {} : {}", severity, deviceId, message);
            }
        }
    }

    /**
     * Marque une alerte comme résolue.
     */
    public void resolveAlert(Long alertId) {
        alertRepository.findById(alertId).ifPresent(alert -> {
            alert.setResolved(true);
            alert.setResolvedAt(LocalDateTime.now());
            alertRepository.save(alert);
            logger.info("Alerte {} résolue.", alertId);
        });
    }

    public List<Alert> getActiveAlerts() {
        return alertRepository.findByResolvedFalseOrderByTriggeredAtDesc();
    }

    public List<Alert> getAllAlerts() {
        return alertRepository.findAllByOrderByTriggeredAtDesc();
    }
}
