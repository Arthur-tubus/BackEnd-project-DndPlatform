package com.yourteam.dnd.scheduling;

import com.yourteam.dnd.reporting.CharacterReportService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.JobExecutionException;
import org.quartz.impl.JobExecutionContextImpl;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportCleanupJobTest {

    @Mock private CharacterReportService reportService;

    @InjectMocks private ReportCleanupJob job;

    @Test
    void execute_defaultRetention_callsServiceOnce() throws Exception {
        // Arrange
        JobExecutionContextImpl context = JobTestSupport.context(ReportCleanupJob.class,
                Map.<String, Object>of("retentionDays", 90), Map.of());
        when(reportService.deleteOlderThan(90)).thenReturn(4);

        // Act
        job.execute(context);

        // Assert
        verify(reportService).deleteOlderThan(90);
        verifyNoMoreInteractions(reportService);
    }

    @Test
    void execute_triggerOverridesRetention_triggerValueWins() throws Exception {
        // Arrange
        JobExecutionContextImpl context = JobTestSupport.context(ReportCleanupJob.class,
                Map.<String, Object>of("retentionDays", 90), Map.<String, Object>of("retentionDays", 30));
        when(reportService.deleteOlderThan(30)).thenReturn(0);

        // Act
        job.execute(context);

        // Assert
        verify(reportService).deleteOlderThan(30);
    }

    @Test
    void execute_missingKey_throwsJobExecutionExceptionNamingTheKeyAndSkipsService() {
        // Arrange
        JobExecutionContextImpl context = JobTestSupport.context(ReportCleanupJob.class, Map.of(), Map.of());

        // Act
        Throwable thrown = catchThrowable(() -> job.execute(context));

        // Assert
        assertThat(thrown).isInstanceOf(JobExecutionException.class).hasMessageContaining("retentionDays");
        verifyNoInteractions(reportService);
    }

    @Test
    void execute_serviceFails_errorIsRecordedWithoutImmediateRefire() {
        // Arrange
        JobExecutionContextImpl context = JobTestSupport.context(ReportCleanupJob.class,
                Map.<String, Object>of("retentionDays", 90), Map.of());
        when(reportService.deleteOlderThan(90)).thenThrow(new IllegalStateException("db down"));

        // Act
        Throwable thrown = catchThrowable(() -> job.execute(context));

        // Assert: стратегія «зафіксувати помилку й чекати наступного запуску»
        assertThat(thrown).isInstanceOf(JobExecutionException.class);
        assertThat(((JobExecutionException) thrown).refireImmediately()).isFalse();
        assertThat(thrown.getCause()).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void job_isAnnotatedToDisallowConcurrentExecution() {
        assertThat(ReportCleanupJob.class.isAnnotationPresent(DisallowConcurrentExecution.class)).isTrue();
    }
}
