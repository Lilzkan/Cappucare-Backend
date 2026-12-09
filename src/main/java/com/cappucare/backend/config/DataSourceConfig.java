package com.cappucare.backend.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.net.URI;

@Configuration
public class DataSourceConfig {

    @Bean
    public DataSource dataSource(
            @Value("${DATABASE_URL:#{null}}") String databaseUrl,
            @Value("${SPRING_DATASOURCE_URL:#{null}}") String springDatasourceUrl,
            @Value("${JDBC_DATABASE_URL:#{null}}") String jdbcDatabaseUrl,
            @Value("${spring.datasource.username:}") String defaultUser,
            @Value("${spring.datasource.password:}") String defaultPass
    ) {
        String rawUrl = springDatasourceUrl;
        if (rawUrl == null || rawUrl.isBlank()) rawUrl = jdbcDatabaseUrl;
        if (rawUrl == null || rawUrl.isBlank()) rawUrl = databaseUrl;

        String jdbcUrl;
        String username = defaultUser;
        String password = defaultPass;

        if (rawUrl != null && !rawUrl.isBlank()) {
            if (rawUrl.startsWith("jdbc:")) {
                jdbcUrl = rawUrl;
            } else if (rawUrl.startsWith("postgres://") || rawUrl.startsWith("postgresql://")) {
                try {
                    URI uri = new URI(rawUrl);
                    String userInfo = uri.getUserInfo();
                    if (userInfo != null && userInfo.contains(":")) {
                        String[] parts = userInfo.split(":", 2);
                        username = parts[0];
                        password = parts[1];
                    }
                    jdbcUrl = "jdbc:postgresql://" + uri.getHost() +
                              (uri.getPort() != -1 ? ":" + uri.getPort() : "") +
                              uri.getPath() +
                              (uri.getQuery() != null ? "?" + uri.getQuery() : "");
                } catch (Exception e) {
                    if (rawUrl.startsWith("postgres://")) {
                        jdbcUrl = "jdbc:postgresql://" + rawUrl.substring("postgres://".length());
                    } else {
                        jdbcUrl = "jdbc:postgresql://" + rawUrl.substring("postgresql://".length());
                    }
                }
            } else {
                jdbcUrl = rawUrl;
            }
        } else {
            jdbcUrl = "jdbc:h2:mem:cappucaredb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE";
            if (username == null || username.isBlank()) username = "SA";
            if (password == null) password = "";
        }

        // HikariCP (incluido por spring-boot-starter-jdbc) en lugar de abrir
        // una conexión nueva por petición con DriverManagerDataSource.
        HikariDataSource dataSource = new HikariDataSource();
        dataSource.setJdbcUrl(jdbcUrl);
        dataSource.setUsername(username);
        dataSource.setPassword(password);
        dataSource.setPoolName("cappucare-pool");
        dataSource.setMaximumPoolSize(10);
        dataSource.setMinimumIdle(1);
        dataSource.setConnectionTimeout(30_000L);
        return dataSource;
    }
}
