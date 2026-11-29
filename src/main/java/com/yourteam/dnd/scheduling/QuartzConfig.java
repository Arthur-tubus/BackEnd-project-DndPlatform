package com.yourteam.dnd.scheduling;

import org.quartz.CronScheduleBuilder;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.TimeZone;

/**
 * Усі завдання й тригери оголошено в одному місці. Кожен має явну назву та групу, а тригер вказує на
 * завдання через JobKey (forJob). Spring Boot сам реєструє ці біни у Quartz JDBC job store.
 */
@Configuration
public class QuartzConfig {

    public static final String REPORTS_GROUP = "reports";
    public static final String MAINTENANCE_GROUP = "maintenance";

    public static final String REPORT_JOB = "characterReport";
    public static final String CLEANUP_JOB = "reportCleanup";

    /** Явний часовий пояс: розклад не залежить від поясу сервера. */
    static final String TIME_ZONE = "Europe/Kyiv";

    // ---------- Завдання 1: звіт про нових персонажів (два тригери) ----------

    @Bean
    public JobDetail characterReportJobDetail() {
        return JobBuilder.newJob(CharacterReportJob.class)
                .withIdentity(REPORT_JOB, REPORTS_GROUP)
                .withDescription("Звіт про нових персонажів за період")
                // значення за замовчуванням, які тригер може перевизначити
                .usingJobData(CharacterReportJob.PARAM_REPORT_TYPE, "DAILY")
                .usingJobData(CharacterReportJob.PARAM_WINDOW_DAYS, 1)
                .usingJobData(CharacterReportJob.PARAM_INCLUDE_TOP_CLASS, true)
                .storeDurably()
                .requestRecovery(true) // після аварійної зупинки запуск повториться; логіка ідемпотентна
                .build();
    }

    @Bean
    public Trigger dailyReportTrigger(@Qualifier("characterReportJobDetail") JobDetail job) {
        return TriggerBuilder.newTrigger()
                .forJob(job)
                .withIdentity("dailyReport", REPORTS_GROUP)
                .withDescription("Щоденний звіт о 03:00 за київським часом")
                .withSchedule(CronScheduleBuilder.cronSchedule("0 0 3 * * ?")
                        .inTimeZone(TimeZone.getTimeZone(TIME_ZONE))
                        // пропущений запуск виконуємо один раз одразу: звіт ідемпотентний
                        .withMisfireHandlingInstructionFireAndProceed())
                .build();
    }

    @Bean
    public Trigger weeklyReportTrigger(@Qualifier("characterReportJobDetail") JobDetail job) {
        return TriggerBuilder.newTrigger()
                .forJob(job)
                .withIdentity("weeklyReport", REPORTS_GROUP)
                .withDescription("Щотижневий звіт у понеділок о 03:30 за київським часом")
                // перевизначає два значення із завдання, а includeTopClass лишається за замовчуванням
                .usingJobData(CharacterReportJob.PARAM_REPORT_TYPE, "WEEKLY")
                .usingJobData(CharacterReportJob.PARAM_WINDOW_DAYS, 7)
                .withSchedule(CronScheduleBuilder.cronSchedule("0 30 3 ? * MON")
                        .inTimeZone(TimeZone.getTimeZone(TIME_ZONE))
                        .withMisfireHandlingInstructionFireAndProceed())
                .build();
    }

    // ---------- Завдання 2: очищення застарілих звітів ----------

    @Bean
    public JobDetail reportCleanupJobDetail() {
        return JobBuilder.newJob(ReportCleanupJob.class)
                .withIdentity(CLEANUP_JOB, MAINTENANCE_GROUP)
                .withDescription("Видалення застарілих звітів")
                .usingJobData(ReportCleanupJob.PARAM_RETENTION_DAYS, 90)
                .storeDurably()
                .requestRecovery(true)
                .build();
    }

    @Bean
    public Trigger nightlyCleanupTrigger(@Qualifier("reportCleanupJobDetail") JobDetail job) {
        return TriggerBuilder.newTrigger()
                .forJob(job)
                .withIdentity("nightlyCleanup", MAINTENANCE_GROUP)
                .withDescription("Нічне очищення о 04:00 за київським часом")
                .withSchedule(CronScheduleBuilder.cronSchedule("0 0 4 * * ?")
                        .inTimeZone(TimeZone.getTimeZone(TIME_ZONE))
                        // пропущене очищення не наздоганяємо: вистачить наступної ночі
                        .withMisfireHandlingInstructionDoNothing())
                .build();
    }
}
