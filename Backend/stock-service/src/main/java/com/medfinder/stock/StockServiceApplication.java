package com.medfinder.stock;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * MS3 - Stocks et disponibilite (port 8083).
 */
@SpringBootApplication //démarre l'application Spring Boot
@EnableDiscoveryClient   // client Eureka (facultatif avec la dépendance, gardé pour la lisibilité)
@EnableFeignClients     // clients OpenFeign vers MS1 et MS2
public class StockServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(StockServiceApplication.class, args);
    }
}
