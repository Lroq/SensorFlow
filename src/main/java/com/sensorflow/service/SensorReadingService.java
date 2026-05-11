package com.sensorflow.service;

import com.sensorflow.dto.MqttPayloadDTO;
import com.sensorflow.model.Sensor;
import com.sensorflow.model.SensorReading;
import com.sensorflow.repository.SensorReadingRepository;
import com.sensorflow.repository.SensorRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class SensorReadingService {

    private static final Logger logger = LoggerFactory.getLogger(SensorReadingService.class);

    @Autowired
    private SensorReadingRepository readingRepository;

    @Autowired
    private SensorRepository sensorRepository;

    /**
     * Persiste une mesure reçue via MQTT.
     * Met également à jour le champ lastSeen du capteur correspondant.
     */
    @Transactional
    public SensorReading saveReading(MqttPayloadDTO dto) {
        SensorReading reading = new SensorReading(
            dto.getDeviceId(),
            dto.getValue(),
            dto.getUnit(),
            dto.getTimestamp() != null ? dto.getTimestamp() : LocalDateTime.now()
        );

        // Mise à jour du lastSeen du capteur
        Optional<Sensor> sensor = sensorRepository.findByDeviceId(dto.getDeviceId());
        sensor.ifPresent(s -> {
            s.setLastSeen(LocalDateTime.now());
            sensorRepository.save(s);
        });

        SensorReading saved = readingRepository.save(reading);
        logger.debug("Mesure sauvegardée : device={} value={}{}", dto.getDeviceId(), dto.getValue(), dto.getUnit());
        return saved;
    }

    /**
     * Récupère les N dernières mesures d'un capteur donné.
     */
    public List<SensorReading> getLatestReadings(String deviceId, int limit) {
        return readingRepository.findTopNByDeviceIdOrderByTimestampDesc(deviceId, limit);
    }

    /**
     * Récupère les mesures d'un capteur sur une plage de temps.
     */
    public List<SensorReading> getReadingsBetween(String deviceId, LocalDateTime from, LocalDateTime to) {
        return readingRepository.findByDeviceIdAndTimestampBetweenOrderByTimestampAsc(deviceId, from, to);
    }

    /**
     * Calcule la moyenne des mesures d'un capteur sur les N dernières minutes.
     */
    public Double getAverageValueLastMinutes(String deviceId, int minutes) {
        LocalDateTime from = LocalDateTime.now().minusMinutes(minutes);
        List<SensorReading> readings = readingRepository
            .findByDeviceIdAndTimestampBetweenOrderByTimestampAsc(deviceId, from, LocalDateTime.now());

        return readings.stream()
            .mapToDouble(SensorReading::getValue)
            .average()
            .orElse(0.0);
    }
}
