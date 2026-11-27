package com.yourteam.dnd.scheduling;

import org.junit.jupiter.api.Test;
import org.quartz.CronExpression;
import org.quartz.CronTrigger;
import org.quartz.JobDataMap;
import org.quartz.JobDetail;
import org.quartz.Trigger;

import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Конфігурація Quartz перевіряється без Spring, планувальника й бази: це звичайні об'єкти. */
class QuartzConfigTest {

    private final QuartzConfig config = new QuartzConfig();

    private final JobDetail reportJob = config.characterReportJobDetail();
    private final JobDetail cleanupJob = config.reportCleanupJobDetail();
    private final Trigger daily = config.dailyReportTrigger(reportJob);
    private final Trigger weekly = config.weeklyReportTrigger(reportJob);
    private final Trigger cleanup = config.nightlyCleanupTrigger(cleanupJob);

    // ---------- завдання й тригери оголошено явно ----------

    @Test
    void jobsAndTriggers_haveExplicitNamesAndGroups() {
        assertThat(reportJob.getKey().getName()).isEqualTo("characterReport");
        assertThat(reportJob.getKey().getGroup()).isEqualTo("reports");
        assertThat(cleanupJob.getKey().getName()).isEqualTo("reportCleanup");
        assertThat(cleanupJob.getKey().getGroup()).isEqualTo("maintenance");

        assertThat(daily.getKey().getName()).isEqualTo("dailyReport");
        assertThat(daily.getKey().getGroup()).isEqualTo("reports");
        assertThat(weekly.getKey().getName()).isEqualTo("weeklyReport");
        assertThat(weekly.getKey().getGroup()).isEqualTo("reports");
        assertThat(cleanup.getKey().getName()).isEqualTo("nightlyCleanup");
        assertThat(cleanup.getKey().getGroup()).isEqualTo("maintenance");
    }

    @Test
    void everyTrigger_pointsToItsJobByJobKey_andReportJobHasTwoTriggers() {
        assertThat(daily.getJobKey()).isEqualTo(reportJob.getKey());
        assertThat(weekly.getJobKey()).isEqualTo(reportJob.getKey());
        assertThat(cleanup.getJobKey()).isEqualTo(cleanupJob.getKey());
    }

    // ---------- JobDataMap: тригер перевизначає значення завдання ----------

    @Test
    void weeklyTrigger_overridesSomeKeys_andKeepsJobDefaultsForTheRest() {
        JobDataMap merged = JobTestSupport.context(reportJob, weekly).getMergedJobDataMap();

        assertThat(merged.getString("reportType")).isEqualTo("WEEKLY");
        assertThat(merged.getInt("windowDays")).isEqualTo(7);
        assertThat(merged.getBoolean("includeTopClass")).isTrue();
    }

    @Test
    void dailyTrigger_withoutOverrides_usesJobDefaults() {
        JobDataMap merged = JobTestSupport.context(reportJob, daily).getMergedJobDataMap();

        assertThat(merged.getString("reportType")).isEqualTo("DAILY");
        assertThat(merged.getInt("windowDays")).isEqualTo(1);
        assertThat(merged.getBoolean("includeTopClass")).isTrue();
    }

    @Test
    void cleanupTrigger_usesRetentionDefaultFromJob() {
        JobDataMap merged = JobTestSupport.context(cleanupJob, cleanup).getMergedJobDataMap();

        assertThat(merged.getInt("retentionDays")).isEqualTo(90);
    }

    // ---------- часовий пояс cron-тригерів ----------

    @Test
    void cronTriggers_haveExplicitKyivTimeZoneInsteadOfSilentGmtFallback() {
        for (Trigger trigger : List.of(daily, weekly, cleanup)) {
            assertThat(((CronTrigger) trigger).getTimeZone().getID()).isEqualTo("Europe/Kyiv");
        }
    }

    @Test
    void dailyTrigger_firesAtThreeInKyiv_whichShiftsInUtcBetweenWinterAndSummer() throws Exception {
        // зима (UTC+2): 03:00 за Києвом це 01:00 UTC; літо (UTC+3): 03:00 за Києвом це 00:00 UTC
        assertThat(nextFire(daily, "2026-01-09T12:00:00Z")).isEqualTo(Instant.parse("2026-01-10T01:00:00Z"));
        assertThat(nextFire(daily, "2026-07-09T12:00:00Z")).isEqualTo(Instant.parse("2026-07-10T00:00:00Z"));
    }

    @Test
    void weeklyTrigger_firesOnMondayAtHalfPastThreeKyivTime() throws Exception {
        // 10 січня 2026 це субота, найближчий понеділок 12 січня о 03:30 за Києвом (01:30 UTC)
        assertThat(nextFire(weekly, "2026-01-10T12:00:00Z")).isEqualTo(Instant.parse("2026-01-12T01:30:00Z"));
    }

    // ---------- misfire ----------

    @Test
    void triggers_haveExplicitMisfireInstructions() {
        assertThat(daily.getMisfireInstruction()).isEqualTo(CronTrigger.MISFIRE_INSTRUCTION_FIRE_ONCE_NOW);
        assertThat(weekly.getMisfireInstruction()).isEqualTo(CronTrigger.MISFIRE_INSTRUCTION_FIRE_ONCE_NOW);
        assertThat(cleanup.getMisfireInstruction()).isEqualTo(CronTrigger.MISFIRE_INSTRUCTION_DO_NOTHING);
    }

    // ---------- властивості завдань ----------

    @Test
    void jobs_areDurableRecoverableAndDisallowConcurrentExecution() {
        for (JobDetail job : List.of(reportJob, cleanupJob)) {
            assertThat(job.isDurable()).isTrue();
            assertThat(job.requestsRecovery()).isTrue();
            assertThat(job.isConcurrentExecutionDisallowed()).isTrue();
        }
    }

    private static Instant nextFire(Trigger trigger, String after) throws Exception {
        CronTrigger cron = (CronTrigger) trigger;
        CronExpression expression = new CronExpression(cron.getCronExpression());
        expression.setTimeZone(cron.getTimeZone());
        Date next = expression.getNextValidTimeAfter(Date.from(Instant.parse(after)));
        return next.toInstant();
    }
}
