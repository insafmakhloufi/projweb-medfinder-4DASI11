package com.medfinder.configserver;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ConfigServerApplicationTests {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void servesPharmacyServiceDefaultAndDockerConfigs() {
        ResponseEntity<String> defaultConfig =
                restTemplate.getForEntity("/pharmacy-service/default", String.class);
        assertThat(defaultConfig.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(defaultConfig.getBody()).contains("pharmacy-service.properties");
        assertThat(defaultConfig.getBody()).contains("medfinder.events");

        ResponseEntity<String> dockerConfig =
                restTemplate.getForEntity("/pharmacy-service/docker", String.class);
        assertThat(dockerConfig.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(dockerConfig.getBody()).contains("pharmacy-service-docker.properties");
        assertThat(dockerConfig.getBody()).contains("jdbc:mysql://mysql:3306/pharmacy_db");
    }
}
