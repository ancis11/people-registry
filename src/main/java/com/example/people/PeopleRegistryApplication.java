package com.example.people;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PeopleRegistryApplication {

    public static void main(String[] args) {
        SpringApplication.run(PeopleRegistryApplication.class, args);
    }
}
