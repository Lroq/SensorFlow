package com.sensorflow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SensorFlowApplication {
    public static void main(String[] args) {
        SpringApplication.run(SensorFlowApplication.class, args);
    }
}
