package com.mediconnect.medicaments;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients
public class Ms1MedicamentsApplication {

    public static void main(String[] args) {
        SpringApplication.run(Ms1MedicamentsApplication.class, args);
    }
}
