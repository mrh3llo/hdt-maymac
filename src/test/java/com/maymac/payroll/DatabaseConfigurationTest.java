package com.maymac.payroll;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.env.SystemEnvironmentPropertySource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DatabaseConfigurationTest {
    @TempDir Path directory;

    private ApplicationContextRunner runner(Map<String, Object> environment) {
        return new ApplicationContextRunner().withInitializer(context -> {
            context.getEnvironment().getPropertySources().replace(
                    StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
                    new SystemEnvironmentPropertySource(
                            StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME, environment));
            new ConfigDataApplicationContextInitializer().initialize(context);
            new com.maymac.payroll.security.EnvDatabaseAliases().postProcessEnvironment(context.getEnvironment(),null);
        });
    }

    @Test
    void readsDbKeysFromLocalEnvFile() throws Exception {
        Path env = directory.resolve(".env");
        Files.writeString(env, "DB_HOST=db.example.com\nDB_PORT=5432\nDB_DATABASE=payroll\n"
                + "DB_USERNAME=payroll_backend\nDB_PASSWORD=test-only-password\nDB_SSLMODE=require\n");
        runner(Map.of())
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
    void readsUppercaseSpringKeysFromLocalEnvFile() throws Exception {
        Path env=directory.resolve(".env");
        Files.writeString(env,"SPRING_DATASOURCE_URL=jdbc:postgresql://pooler.example.com/postgres?sslmode=require\n"
            +"SPRING_DATASOURCE_USERNAME=test_backend\nSPRING_DATASOURCE_PASSWORD=test-only-password\n");
        runner(Map.of()).withPropertyValues("spring.config.import="+env.toUri()+"[.properties]").run(context->{
            assertEquals("jdbc:postgresql://pooler.example.com/postgres?sslmode=require",context.getEnvironment().getProperty("spring.datasource.url"));
            assertEquals("test_backend",context.getEnvironment().getProperty("spring.datasource.username"));
            assertEquals("test-only-password",context.getEnvironment().getProperty("spring.datasource.password"));
        });
    }

    @Test
    void connectionCheckRejectsMissingKeysWithoutNetwork() throws Exception {
        String javaCommand = Path.of(System.getProperty("java.home"), "bin",
                System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java").toString();
        try (var source = getClass().getResourceAsStream("/CheckDatabase.java")) {
            assertNotNull(source, "CheckDatabase.java must be copied from scripts into test resources");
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
        runner(Map.of(
                        "SPRING_DATASOURCE_URL", "jdbc:postgresql://override.example.com/postgres?sslmode=require",
                        "SPRING_DATASOURCE_USERNAME", "override_user",
                        "SPRING_DATASOURCE_PASSWORD", "test-only-password"))
                .withPropertyValues("spring.config.import=optional:classpath:unused.properties")
                .run(context -> {
                    assertEquals("jdbc:postgresql://override.example.com/postgres?sslmode=require",
                            context.getEnvironment().getProperty("spring.datasource.url"));
                    assertEquals("override_user", context.getEnvironment().getProperty("spring.datasource.username"));
                    assertEquals("test-only-password", context.getEnvironment().getProperty("spring.datasource.password"));
                });
    }
    @Test
    void missingDatabaseConfigurationStillFailsFast() {
        runner(Map.of())
                .withPropertyValues("spring.config.import=optional:classpath:unused.properties")
                .run(context -> assertThrows(IllegalArgumentException.class,
                        () -> context.getEnvironment().getProperty("spring.datasource.url")));
    }
}
