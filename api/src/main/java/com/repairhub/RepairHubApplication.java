package com.repairhub;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class RepairHubApplication {

    public static void main(String[] args) {
        SpringApplication.run(RepairHubApplication.class, args);
    }
}
