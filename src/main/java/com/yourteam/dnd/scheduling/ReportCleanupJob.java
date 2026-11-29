package com.yourteam.dnd.scheduling;

import com.yourteam.dnd.reporting.CharacterReportService;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobDataMap;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Легке завдання очищення. Стратегія збою: помилку фіксуємо в лозі й чекаємо наступного запланованого
 * запуску (негайних повторів немає), бо очищення не термінове й наступної ночі воно просто доробить своє.
 */
@DisallowConcurrentExecution
public class ReportCleanupJob implements Job {

    public static final String PARAM_RETENTION_DAYS = "retentionDays";

    private static final Logger log = LoggerFactory.getLogger(ReportCleanupJob.class);

    private final CharacterReportService reportService;

    public ReportCleanupJob(CharacterReportService reportService) {
        this.reportService = reportService;
    }

    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        JobDataMap data = context.getMergedJobDataMap();

        int retentionDays;
        try {
            retentionDays = JobParams.requireInt(data, PARAM_RETENTION_DAYS);
        } catch (IllegalArgumentException e) {
            throw new JobExecutionException("Невірні параметри завдання "
                    + context.getJobDetail().getKey() + ": " + e.getMessage(), e, false);
        }

        try {
            int deleted = reportService.deleteOlderThan(retentionDays);
            log.info("Очищення звітів: видалено {} записів старше {} діб", deleted, retentionDays);
        } catch (RuntimeException e) {
            log.error("Збій очищення звітів, чекаємо наступного запланованого запуску", e);
            throw new JobExecutionException(e, false);
        }
    }
}
