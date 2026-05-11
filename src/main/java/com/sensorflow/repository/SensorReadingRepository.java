package com.sensorflow.repository;

import com.sensorflow.model.SensorReading;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface SensorReadingRepository extends JpaRepository<SensorReading, Long> {

    @Query("SELECT r FROM SensorReading r WHERE r.deviceId = :deviceId ORDER BY r.timestamp DESC LIMIT :limit")
    List<SensorReading> findTopNByDeviceIdOrderByTimestampDesc(
        @Param("deviceId") String deviceId,
        @Param("limit") int limit
    );

    List<SensorReading> findByDeviceIdAndTimestampBetweenOrderByTimestampAsc(
        String deviceId,
        LocalDateTime from,
        LocalDateTime to
    );
}
