package com.vaibhav.resolviq;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ResolvIQApplication {
    public static void main(String[] args) {
        SpringApplication.run(ResolvIQApplication.class, args);
    }
}
