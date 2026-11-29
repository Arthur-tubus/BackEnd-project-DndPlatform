package com.yourteam.dnd.scheduling;

import org.quartz.Job;
import org.quartz.JobBuilder;
import org.quartz.JobDataMap;
import org.quartz.JobDetail;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.quartz.impl.JobExecutionContextImpl;
import org.quartz.spi.OperableTrigger;
import org.quartz.spi.TriggerFiredBundle;

import java.time.Instant;
import java.util.Date;
import java.util.Map;

/**
 * Створює справжній JobExecutionContext без запуску планувальника, бази й Spring.
 * Його getMergedJobDataMap() об'єднує дані завдання й тригера так само, як це робить Quartz.
 */
final class JobTestSupport {

    private static final Date FIXED = Date.from(Instant.parse("2026-01-01T00:00:00Z"));

    private JobTestSupport() {
    }

    static JobExecutionContextImpl context(JobDetail jobDetail, Trigger trigger) {
        TriggerFiredBundle bundle = new TriggerFiredBundle(
                jobDetail, (OperableTrigger) trigger, null, false, FIXED, FIXED, null, null);
        return new JobExecutionContextImpl(null, bundle, null);
    }

    static JobExecutionContextImpl context(Class<? extends Job> jobClass,
                                           Map<String, Object> jobDefaults, Map<String, Object> triggerOverrides) {
        JobDetail jobDetail = JobBuilder.newJob(jobClass)
                .withIdentity("job", "test")
                .usingJobData(new JobDataMap(jobDefaults))
                .build();
        Trigger trigger = TriggerBuilder.newTrigger()
                .withIdentity("trigger", "test")
                .forJob(jobDetail)
                .usingJobData(new JobDataMap(triggerOverrides))
                .startNow()
                .build();
        return context(jobDetail, trigger);
    }
}
