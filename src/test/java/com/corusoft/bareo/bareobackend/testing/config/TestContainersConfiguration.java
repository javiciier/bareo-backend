/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.bareobackend.testing.config;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

@TestConfiguration(proxyBeanMethods = false)
public class TestContainersConfiguration {
    private static final String CONTAINER_IMAGE_NAME = "postgis/postgis";
    private static final String CONTAINER_IMAGE_VERSION = "18-3.7-alpine";

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        String SQL_SCHEMA_FILE_NAME = "postgis/schema.sql";

        DockerImageName dockerImageName = DockerImageName.parse(CONTAINER_IMAGE_NAME + ":" + CONTAINER_IMAGE_VERSION)
                .asCompatibleSubstituteFor("postgres");

        PostgreSQLContainer container = new PostgreSQLContainer(dockerImageName)
                .withDatabaseName("bareo")
                .withUsername("testuser")
                .withPassword("password");

        MountableFile schemaSqlFile = MountableFile.forClasspathResource(SQL_SCHEMA_FILE_NAME);
        container.withCopyFileToContainer(schemaSqlFile, "/docker-entrypoint-initdb.d/init.sql");

        container.start();
        return container;
    }
}
