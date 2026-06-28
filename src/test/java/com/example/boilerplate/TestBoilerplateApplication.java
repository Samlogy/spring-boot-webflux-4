package com.example.boilerplate;

import com.example.boilerplate.config.TestcontainersConfig;
import org.springframework.boot.SpringApplication;

/** Entry point for running the app locally with Testcontainers (no real DB needed). */
public class TestBoilerplateApplication {

    public static void main(String[] args) {
        SpringApplication.from(BoilerplateApplication::main)
                .with(TestcontainersConfig.class)
                .run(args);
    }
}
