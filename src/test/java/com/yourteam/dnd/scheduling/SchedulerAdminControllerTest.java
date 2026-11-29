package com.yourteam.dnd.scheduling;

import com.yourteam.dnd.reporting.CharacterReport;
import com.yourteam.dnd.reporting.CharacterReportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Standalone MockMvc без Spring-контексту; перевірка ролі ADMIN робиться @PreAuthorize у застосунку. */
@ExtendWith(MockitoExtension.class)
class SchedulerAdminControllerTest {

    private static final JobKey REPORT_JOB = JobKey.jobKey("characterReport", "reports");

    @Mock private Scheduler scheduler;
    @Mock private CharacterReportService reportService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new SchedulerAdminController(scheduler, reportService)).build();
    }

    @Test
    void reports_reportsExist_returnsThemAsJson() throws Exception {
        // Arrange
        CharacterReport report = new CharacterReport();
        report.setReportType("DAILY");
        report.setPeriodEnd(LocalDate.of(2026, 3, 10));
        report.setWindowDays(1);
        report.setNewCharacters(5);
        report.setTopClass("Fighter");
        report.setGeneratedAt(LocalDateTime.of(2026, 3, 10, 3, 0));
        when(reportService.findAll()).thenReturn(List.of(report));

        // Act + Assert
        mockMvc.perform(get("/api/admin/reports"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reportType").value("DAILY"))
                .andExpect(jsonPath("$[0].newCharacters").value(5))
                .andExpect(jsonPath("$[0].topClass").value("Fighter"));
    }

    @Test
    void runNow_existingJob_triggersItAndReturnsAccepted() throws Exception {
        // Arrange
        when(scheduler.checkExists(REPORT_JOB)).thenReturn(true);

        // Act + Assert
        mockMvc.perform(post("/api/admin/jobs/reports/characterReport/run"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.job").value("reports.characterReport"))
                .andExpect(jsonPath("$.status").value("triggered"));
        verify(scheduler).triggerJob(REPORT_JOB);
    }

    @Test
    void runNow_unknownJob_returnsNotFoundAndDoesNotTrigger() throws Exception {
        // Arrange
        when(scheduler.checkExists(JobKey.jobKey("missing", "reports"))).thenReturn(false);

        // Act + Assert
        mockMvc.perform(post("/api/admin/jobs/reports/missing/run"))
                .andExpect(status().isNotFound());
        verify(scheduler, never()).triggerJob(any(JobKey.class));
    }

    @Test
    void runNow_schedulerFails_returnsServerError() throws Exception {
        // Arrange
        when(scheduler.checkExists(REPORT_JOB)).thenThrow(new SchedulerException("db down"));

        // Act + Assert
        mockMvc.perform(post("/api/admin/jobs/reports/characterReport/run"))
                .andExpect(status().isInternalServerError());
    }
}
