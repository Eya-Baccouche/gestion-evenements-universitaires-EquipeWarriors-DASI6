package com.universite.evenements;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class EvenementsApplication {

    public static void main(String[] args) {
        SpringApplication.run(EvenementsApplication.class, args);
    }
}
