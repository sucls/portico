package com.cycads.uaa.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Portico 统一认证平台启动类。
 */
@SpringBootApplication(scanBasePackages = "com.cycads.uaa")
@EntityScan(basePackages = "com.cycads.uaa.identity.entity")
@EnableJpaRepositories(basePackages = "com.cycads.uaa.identity.repository")
public class UaaServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(UaaServerApplication.class, args);
    }
}
