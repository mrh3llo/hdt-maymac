package com.maymac.payroll;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DatabaseConfigurationTest {
    @TempDir Path directory;

    @Test
    void readsDbKeysFromLocalEnvFile() throws Exception {
        Path env = directory.resolve(".env");
        Files.writeString(env, "DB_HOST=db.example.com\nDB_PORT=5432\nDB_DATABASE=payroll\n"
                + "DB_USERNAME=payroll_backend\nDB_PASSWORD=test-only-password\nDB_SSLMODE=require\n");
        new ApplicationContextRunner()
                .withInitializer(new ConfigDataApplicationContextInitializer())
                .withPropertyValues("spring.config.import=" + env.toUri() + "[.properties]")
                .run(context -> {
                    var properties = context.getEnvironment();
                    assertEquals("jdbc:postgresql://db.example.com:5432/payroll?sslmode=require",
                            properties.getProperty("spring.datasource.url"));
                    assertEquals("payroll_backend", properties.getProperty("spring.datasource.username"));
                    assertEquals("test-only-password", properties.getProperty("spring.datasource.password"));
                });
    }

    @Test
    void connectionCheckRejectsMissingKeysWithoutNetwork() throws Exception {
        String javaCommand = Path.of(System.getProperty("java.home"), "bin",
                System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java").toString();
        try (var source = getClass().getResourceAsStream("/CheckDatabase.java")) {
            Files.copy(source, directory.resolve("CheckDatabase.java"));
        }
        ProcessBuilder process = new ProcessBuilder(javaCommand, "CheckDatabase.java");
        process.directory(directory.toFile()).redirectErrorStream(true);
        process.environment().keySet().removeIf(key -> key.startsWith("DB_")
                || key.startsWith("SPRING_DATASOURCE_"));
        Process running = process.start();
        String output = new String(running.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        assertEquals(2, running.waitFor(), output);
        assertEquals("MISSING: DB_HOST", output.trim());
    }

    @Test
    void springDatasourceKeysOverrideDbAliases() {
        new ApplicationContextRunner()
                .withInitializer(new ConfigDataApplicationContextInitializer())
                .withPropertyValues("spring.config.import=optional:classpath:unused.properties",
                        "SPRING_DATASOURCE_URL=jdbc:postgresql://override.example.com/postgres?sslmode=require",
                        "SPRING_DATASOURCE_USERNAME=override_user",
                        "SPRING_DATASOURCE_PASSWORD=test-only-password")
                .run(context -> {
                    assertEquals("jdbc:postgresql://override.example.com/postgres?sslmode=require",
                            context.getEnvironment().getProperty("spring.datasource.url"));
                    assertEquals("override_user", context.getEnvironment().getProperty("spring.datasource.username"));
                });
    }
}
