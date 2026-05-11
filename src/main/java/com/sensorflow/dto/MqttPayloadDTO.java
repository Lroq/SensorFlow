package com.sensorflow.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalDateTime;

/**
 * DTO représentant le payload JSON reçu via MQTT.
 * Format attendu des capteurs :
 * {
 *   "value": 23.5,
 *   "unit": "°C",
 *   "timestamp": "2025-10-01T14:30:00"
 * }
 * Le champ deviceId est injecté depuis le topic MQTT, pas depuis le payload.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class MqttPayloadDTO {

    private String deviceId;
    private Double value;
    private String unit;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime timestamp;

    public MqttPayloadDTO() {}

    public String getDeviceId() { return deviceId; }
    public void setDeviceId(String deviceId) { this.deviceId = deviceId; }

    public Double getValue() { return value; }
    public void setValue(Double value) { this.value = value; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
}
