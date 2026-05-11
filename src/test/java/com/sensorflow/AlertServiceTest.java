package com.sensorflow;

import com.sensorflow.dto.MqttPayloadDTO;
import com.sensorflow.model.Alert;
import com.sensorflow.repository.AlertRepository;
import com.sensorflow.repository.SensorRepository;
import com.sensorflow.service.AlertService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AlertService - Tests unitaires")
class AlertServiceTest {

    @Mock
    private AlertRepository alertRepository;

    @Mock
    private SensorRepository sensorRepository;

    @InjectMocks
    private AlertService alertService;

    private MqttPayloadDTO buildPayload(String deviceId, Double value, String unit) {
        MqttPayloadDTO dto = new MqttPayloadDTO();
        dto.setDeviceId(deviceId);
        dto.setValue(value);
        dto.setUnit(unit);
        return dto;
    }

    @Test
    @DisplayName("Aucune alerte si valeur sous les seuils")
    void shouldNotCreateAlertWhenValueBelowThreshold() {
        // Arrange
        MqttPayloadDTO dto = buildPayload("esp32-001", 22.0, "°C"); // sous 30°C

        // Act
        alertService.checkThresholds(dto);

        // Assert
        verify(alertRepository, never()).save(any());
    }

    @Test
    @DisplayName("Alerte WARNING si valeur entre les seuils")
    void shouldCreateWarningAlertWhenValueBetweenThresholds() {
        // Arrange
        MqttPayloadDTO dto = buildPayload("esp32-001", 35.0, "°C"); // entre 30 et 40
        when(alertRepository.existsByDeviceIdAndSeverityAndResolvedFalse(
            eq("esp32-001"), eq(Alert.AlertSeverity.WARNING))).thenReturn(false);

        // Act
        alertService.checkThresholds(dto);

        // Assert
        verify(alertRepository, times(1)).save(argThat(alert ->
            alert.getSeverity() == Alert.AlertSeverity.WARNING &&
            alert.getDeviceId().equals("esp32-001")
        ));
    }

    @Test
    @DisplayName("Alerte CRITICAL si valeur dépasse le seuil critique")
    void shouldCreateCriticalAlertWhenValueAboveCriticalThreshold() {
        // Arrange
        MqttPayloadDTO dto = buildPayload("esp32-002", 42.0, "°C"); // au-dessus de 40
        when(alertRepository.existsByDeviceIdAndSeverityAndResolvedFalse(
            eq("esp32-002"), eq(Alert.AlertSeverity.CRITICAL))).thenReturn(false);

        // Act
        alertService.checkThresholds(dto);

        // Assert
        verify(alertRepository, times(1)).save(argThat(alert ->
            alert.getSeverity() == Alert.AlertSeverity.CRITICAL
        ));
    }

    @Test
    @DisplayName("Anti-spam : pas de doublon si alerte déjà ouverte")
    void shouldNotCreateDuplicateAlertWhenAlreadyOpen() {
        // Arrange
        MqttPayloadDTO dto = buildPayload("esp32-001", 35.0, "°C");
        when(alertRepository.existsByDeviceIdAndSeverityAndResolvedFalse(
            eq("esp32-001"), eq(Alert.AlertSeverity.WARNING))).thenReturn(true); // déjà ouverte

        // Act
        alertService.checkThresholds(dto);

        // Assert
        verify(alertRepository, never()).save(any());
    }

    @Test
    @DisplayName("Unité inconnue - aucune alerte déclenchée")
    void shouldIgnoreUnknownUnit() {
        // Arrange
        MqttPayloadDTO dto = buildPayload("device-001", 9999.0, "lux"); // unité inconnue

        // Act
        alertService.checkThresholds(dto);

        // Assert
        verify(alertRepository, never()).save(any());
    }
}
