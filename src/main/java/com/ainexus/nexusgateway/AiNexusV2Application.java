package com.ainexus.nexusgateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Starts AI Nexus. Spring finds the classes in this package and below it, and creates them. */
@SpringBootApplication
public class AiNexusV2Application {

    public static void main(String[] args) {
        SpringApplication.run(AiNexusV2Application.class, args);
    }

}
