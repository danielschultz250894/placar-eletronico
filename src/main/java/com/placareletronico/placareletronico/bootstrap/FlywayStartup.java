package com.placareletronico.placareletronico.bootstrap;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import org.flywaydb.core.Flyway;

@Singleton
@Startup
public class FlywayStartup {

    @PostConstruct
    public void migrate() {
        String dbHost = getEnv("DB_HOST", "db");
        int dbPort = Integer.parseInt(getEnv("DB_PORT", "5432"));
        String dbName = getEnv("DB_NAME", "placar");
        String dbUser = getEnv("DB_USER", "placar");
        String dbPassword = getEnv("DB_PASSWORD", "placar");
        String jdbcUrl = String.format("jdbc:postgresql://%s:%d/%s", dbHost, dbPort, dbName);
        Flyway flyway = Flyway.configure()
                .driver("org.postgresql.Driver")
                .dataSource(jdbcUrl, dbUser, dbPassword)
                .locations("classpath:db/migration")
                .baselineOnMigrate(true)
                .load();
        flyway.migrate();
    }

    private static String getEnv(String key, String def) {
        String v = System.getenv(key);
        return v != null ? v : System.getProperty(key, def);
    }
}


