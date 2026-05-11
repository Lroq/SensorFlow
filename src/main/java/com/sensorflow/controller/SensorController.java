package com.sensorflow.controller;

import com.sensorflow.model.Sensor;
import com.sensorflow.model.SensorReading;
import com.sensorflow.repository.SensorRepository;
import com.sensorflow.service.SensorReadingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * SensorController expose l'API REST pour la gestion des capteurs et de leurs mesures.
 *
 * Routes :
 *   GET  /api/sensors              - Liste tous les capteurs enregistrés
 *   GET  /api/sensors/{deviceId}   - Détail d'un capteur
 *   POST /api/sensors              - Enregistrement d'un nouveau capteur
 *   GET  /api/sensors/{deviceId}/readings         - Dernières mesures
 *   GET  /api/sensors/{deviceId}/readings/range   - Mesures sur plage de temps
 *   GET  /api/sensors/{deviceId}/average          - Moyenne des N dernières minutes
 */
@RestController
@RequestMapping("/api/sensors")
public class SensorController {

    @Autowired
    private SensorRepository sensorRepository;

    @Autowired
    private SensorReadingService readingService;

    /**
     * GET /api/sensors
     * Retourne la liste de tous les capteurs, actifs ou non.
     */
    @GetMapping
    public ResponseEntity<List<Sensor>> getAllSensors() {
        return ResponseEntity.ok(sensorRepository.findAll());
    }

    /**
     * GET /api/sensors/{deviceId}
     * Retourne les informations d'un capteur par son deviceId.
     */
    @GetMapping("/{deviceId}")
    public ResponseEntity<Sensor> getSensor(@PathVariable String deviceId) {
        return sensorRepository.findByDeviceId(deviceId)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    /**
     * POST /api/sensors
     * Enregistre un nouveau capteur dans le système.
     */
    @PostMapping
    public ResponseEntity<Sensor> registerSensor(@RequestBody Sensor sensor) {
        if (sensorRepository.findByDeviceId(sensor.getDeviceId()).isPresent()) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(sensorRepository.save(sensor));
    }

    /**
     * GET /api/sensors/{deviceId}/readings?limit=50
     * Retourne les N dernières mesures d'un capteur (défaut : 50).
     */
    @GetMapping("/{deviceId}/readings")
    public ResponseEntity<List<SensorReading>> getLatestReadings(
        @PathVariable String deviceId,
        @RequestParam(defaultValue = "50") int limit
    ) {
        return ResponseEntity.ok(readingService.getLatestReadings(deviceId, limit));
    }

    /**
     * GET /api/sensors/{deviceId}/readings/range?from=...&to=...
     * Retourne les mesures sur une plage de temps définie.
     */
    @GetMapping("/{deviceId}/readings/range")
    public ResponseEntity<List<SensorReading>> getReadingsInRange(
        @PathVariable String deviceId,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to
    ) {
        return ResponseEntity.ok(readingService.getReadingsBetween(deviceId, from, to));
    }

    /**
     * GET /api/sensors/{deviceId}/average?minutes=10
     * Retourne la moyenne des mesures sur les N dernières minutes.
     */
    @GetMapping("/{deviceId}/average")
    public ResponseEntity<Double> getAverage(
        @PathVariable String deviceId,
        @RequestParam(defaultValue = "10") int minutes
    ) {
        return ResponseEntity.ok(readingService.getAverageValueLastMinutes(deviceId, minutes));
    }
}
