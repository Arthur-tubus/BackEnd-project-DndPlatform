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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@ExtendWith(MockitoExtension.class)
class CharacterReportJobTest {

    @Mock private CharacterReportService reportService;

    @InjectMocks private CharacterReportJob job;

    private static final Map<String, Object> DEFAULTS =
            Map.<String, Object>of("reportType", "DAILY", "windowDays", 1, "includeTopClass", true);

    @Test
    void execute_triggerOverridesSomeKeys_callsServiceOnceWithMergedValues() throws Exception {
        // Arrange
        JobExecutionContextImpl context = JobTestSupport.context(CharacterReportJob.class, DEFAULTS,
                Map.<String, Object>of("reportType", "WEEKLY", "windowDays", 7));

        // Act
        job.execute(context);

        // Assert: один виклик сервісу, значення тригера мають пріоритет, includeTopClass із завдання
        verify(reportService).generate("WEEKLY", 7, true);
        verifyNoMoreInteractions(reportService);
    }

    @Test
    void execute_missingKey_throwsJobExecutionExceptionNamingTheKeyAndSkipsService() {
        // Arrange (немає windowDays)
        JobExecutionContextImpl context = JobTestSupport.context(CharacterReportJob.class,
                Map.<String, Object>of("reportType", "DAILY", "includeTopClass", true), Map.of());

        // Act
        Throwable thrown = catchThrowable(() -> job.execute(context));

        // Assert
        assertThat(thrown).isInstanceOf(JobExecutionException.class).hasMessageContaining("windowDays");
        assertThat(((JobExecutionException) thrown).refireImmediately()).isFalse();
        verifyNoInteractions(reportService);
    }

    @Test
    void execute_keyWithTypo_throwsJobExecutionExceptionInsteadOfUsingSilentDefault() {
        // Arrange (windowDay замість windowDays)
        JobExecutionContextImpl context = JobTestSupport.context(CharacterReportJob.class,
                Map.<String, Object>of("reportType", "DAILY", "windowDay", 1, "includeTopClass", true), Map.of());

        // Act
        Throwable thrown = catchThrowable(() -> job.execute(context));

        // Assert
        assertThat(thrown).isInstanceOf(JobExecutionException.class).hasMessageContaining("windowDays");
        verifyNoInteractions(reportService);
    }

    @Test
    void execute_valueIsNotANumber_throwsJobExecutionExceptionWithKeyAndValue() {
        // Arrange
        JobExecutionContextImpl context = JobTestSupport.context(CharacterReportJob.class, DEFAULTS,
                Map.<String, Object>of("windowDays", "abc"));

        // Act
        Throwable thrown = catchThrowable(() -> job.execute(context));

        // Assert
        assertThat(thrown).isInstanceOf(JobExecutionException.class)
                .hasMessageContaining("windowDays").hasMessageContaining("abc");
        verifyNoInteractions(reportService);
    }

    @Test
    void execute_serviceFailsAndAttemptsRemain_requestsImmediateRefire() {
        // Arrange
        doThrow(new IllegalStateException("db down")).when(reportService).generate(any(), anyInt(), anyBoolean());
        JobExecutionContextImpl context = JobTestSupport.context(CharacterReportJob.class, DEFAULTS, Map.of());

        // Act
        Throwable thrown = catchThrowable(() -> job.execute(context));

        // Assert
        assertThat(thrown).isInstanceOf(JobExecutionException.class);
        assertThat(((JobExecutionException) thrown).refireImmediately()).isTrue();
        assertThat(thrown.getCause()).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void execute_serviceFailsAndAttemptsExhausted_doesNotRefireAnymore() {
        // Arrange
        doThrow(new IllegalStateException("db down")).when(reportService).generate(any(), anyInt(), anyBoolean());
        JobExecutionContextImpl context = JobTestSupport.context(CharacterReportJob.class, DEFAULTS, Map.of());
        for (int i = 0; i < CharacterReportJob.MAX_REFIRES; i++) {
            context.incrementRefireCount();
        }

        // Act
        Throwable thrown = catchThrowable(() -> job.execute(context));

        // Assert
        assertThat(thrown).isInstanceOf(JobExecutionException.class);
        assertThat(((JobExecutionException) thrown).refireImmediately()).isFalse();
    }

    @Test
    void execute_persistentFailure_stopsAfterFirstAttemptPlusMaxRefires() {
        // Arrange: імітуємо Quartz, який повторює запуск, поки завдання просить refire
        doThrow(new IllegalStateException("db down")).when(reportService).generate(any(), anyInt(), anyBoolean());
        JobExecutionContextImpl context = JobTestSupport.context(CharacterReportJob.class, DEFAULTS, Map.of());
        int attempts = 0;
        JobExecutionException last;

        // Act
        do {
            attempts++;
            last = (JobExecutionException) catchThrowable(() -> job.execute(context));
            context.incrementRefireCount();
        } while (last.refireImmediately() && attempts < 100);

        // Assert: нескінченного циклу немає
        assertThat(attempts).isEqualTo(CharacterReportJob.MAX_REFIRES + 1);
        verify(reportService, times(CharacterReportJob.MAX_REFIRES + 1)).generate("DAILY", 1, true);
    }

    @Test
    void job_isAnnotatedToDisallowConcurrentExecution() {
        assertThat(CharacterReportJob.class.isAnnotationPresent(DisallowConcurrentExecution.class)).isTrue();
    }
}
