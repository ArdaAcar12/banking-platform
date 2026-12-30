package com.bank.banking_platform;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.springframework.boot.test.context.SpringBootTest;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@DisabledIf(value = "dockerAvailable", disabledReason = "Docker not available in this environment")
@Testcontainers
@SpringBootTest
class BankingPlatformApplicationTests {

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer();

    @org.springframework.test.context.DynamicPropertySource
    static void registerPostgresProperties(org.springframework.test.context.DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    static boolean dockerAvailable() {
        try {
            Process process = Runtime.getRuntime().exec("docker --version");
            process.waitFor();
            return process.exitValue() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    @Test
    void contextLoads() {
    }
}
