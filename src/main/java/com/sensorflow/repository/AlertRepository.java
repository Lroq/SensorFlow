package com.sensorflow.repository;

import com.sensorflow.model.Alert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface AlertRepository extends JpaRepository<Alert, Long> {
    List<Alert> findByResolvedFalseOrderByTriggeredAtDesc();
    List<Alert> findAllByOrderByTriggeredAtDesc();
    boolean existsByDeviceIdAndSeverityAndResolvedFalse(String deviceId, Alert.AlertSeverity severity);
}
