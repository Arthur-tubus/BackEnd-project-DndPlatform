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
 * Легке завдання: читає параметри з об'єднаного JobDataMap і робить один виклик сервісу.
 * Стратегія збою: повторний запуск одразу, але не більше MAX_REFIRES разів, далі помилка фіксується
 * й завдання чекає наступного запланованого запуску. Нескінченного циклу немає.
 */
@DisallowConcurrentExecution
public class CharacterReportJob implements Job {

    public static final String PARAM_REPORT_TYPE = "reportType";
    public static final String PARAM_WINDOW_DAYS = "windowDays";
    public static final String PARAM_INCLUDE_TOP_CLASS = "includeTopClass";

    /** Скільки разів повторювати запуск після збою (поверх першої спроби). */
    static final int MAX_REFIRES = 3;

    private static final Logger log = LoggerFactory.getLogger(CharacterReportJob.class);

    private final CharacterReportService reportService;

    public CharacterReportJob(CharacterReportService reportService) {
        this.reportService = reportService;
    }

    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        JobDataMap data = context.getMergedJobDataMap();

        String reportType;
        int windowDays;
        boolean includeTopClass;
        try {
            reportType = JobParams.requireString(data, PARAM_REPORT_TYPE);
            windowDays = JobParams.requireInt(data, PARAM_WINDOW_DAYS);
            includeTopClass = JobParams.requireBoolean(data, PARAM_INCLUDE_TOP_CLASS);
        } catch (IllegalArgumentException e) {
            // Помилка конфігурації: повторювати немає сенсу.
            throw new JobExecutionException("Невірні параметри завдання "
                    + context.getJobDetail().getKey() + ": " + e.getMessage(), e, false);
        }

        try {
            reportService.generate(reportType, windowDays, includeTopClass);
        } catch (RuntimeException e) {
            boolean refire = context.getRefireCount() < MAX_REFIRES;
            log.error("Збій завдання {} (повторних запусків уже {}), повторити: {}",
                    context.getJobDetail().getKey(), context.getRefireCount(), refire, e);
            throw new JobExecutionException(e, refire);
        }
    }
}
