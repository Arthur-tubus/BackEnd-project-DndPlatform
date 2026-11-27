package com.yourteam.dnd.scheduling;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.util.StreamUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Розклад зберігається в БД, а схему QRTZ_* створює лише Liquibase.
 * Перевіряємо конфігурацію й ресурси, не запускаючи Spring, базу чи планувальник.
 */
class QuartzScheduleStorageTest {

    private static final List<String> QUARTZ_TABLES = List.of(
            "qrtz_job_details", "qrtz_triggers", "qrtz_simple_triggers", "qrtz_cron_triggers",
            "qrtz_simprop_triggers", "qrtz_blob_triggers", "qrtz_calendars", "qrtz_paused_trigger_grps",
            "qrtz_fired_triggers", "qrtz_scheduler_state", "qrtz_locks");

    @Test
    void applicationYaml_usesJdbcJobStore_andSpringBootDoesNotCreateTheSchema() {
        // Arrange
        YamlPropertiesFactoryBean factory = new YamlPropertiesFactoryBean();
        factory.setResources(new ClassPathResource("application.yml"));

        // Act
        Properties properties = factory.getObject();

        // Assert
        assertThat(properties).isNotNull();
        assertThat(properties.getProperty("spring.quartz.job-store-type")).isEqualTo("jdbc");
        assertThat(properties.getProperty("spring.quartz.jdbc.initialize-schema")).isEqualTo("never");
        assertThat(properties.getProperty("spring.quartz.properties.org.quartz.jobStore.driverDelegateClass"))
                .isEqualTo("org.quartz.impl.jdbcjobstore.PostgreSQLDelegate");
    }

    @Test
    void liquibaseMasterChangelog_includesTheQuartzSchemaChangeSet() throws IOException {
        // Arrange + Act
        String master = read("db/changelog/db.changelog-master.yaml");
        String quartzChangeSet = read("db/changelog/changes/003-quartz-schema.yaml");

        // Assert
        assertThat(master).contains("changes/003-quartz-schema.yaml");
        assertThat(quartzChangeSet).contains("quartz-tables-postgres.sql");
    }

    @Test
    void quartzSqlFile_createsEveryQrtzTable() throws IOException {
        // Arrange + Act
        String sql = read("db/changelog/changes/quartz-tables-postgres.sql").toLowerCase();

        // Assert
        for (String table : QUARTZ_TABLES) {
            assertThat(sql).as("таблиця %s", table).contains("create table " + table);
        }
    }

    private static String read(String path) throws IOException {
        return StreamUtils.copyToString(new ClassPathResource(path).getInputStream(), StandardCharsets.UTF_8);
    }
}
