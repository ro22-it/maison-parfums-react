package ru.maisonparfums;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MaisonParfumsApplication {

    public static void main(String[] args) {
        SpringApplication.run(MaisonParfumsApplication.class, args);
    }

}
