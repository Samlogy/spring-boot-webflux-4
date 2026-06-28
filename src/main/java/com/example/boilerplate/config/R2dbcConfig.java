package com.example.boilerplate.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.r2dbc.config.EnableR2dbcAuditing;
import org.springframework.data.r2dbc.repository.config.EnableR2dbcRepositories;

@Configuration
@EnableR2dbcAuditing
@EnableR2dbcRepositories(basePackages = "com.example.boilerplate")
public class R2dbcConfig {
    // Spring Boot auto-configures the ConnectionFactory from spring.r2dbc.*
    // @EnableR2dbcAuditing activates @CreatedDate / @LastModifiedDate on entities.
}
