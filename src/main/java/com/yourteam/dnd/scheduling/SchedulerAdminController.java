package com.yourteam.dnd.scheduling;

import com.yourteam.dnd.reporting.CharacterReportResponse;
import com.yourteam.dnd.reporting.CharacterReportService;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

/** Допоміжні ендпоінти адміністратора: подивитися звіти й запустити завдання не чекаючи розкладу. */
@RestController
@RequestMapping("/api/admin")
public class SchedulerAdminController {

    private final Scheduler scheduler;
    private final CharacterReportService reportService;

    public SchedulerAdminController(Scheduler scheduler, CharacterReportService reportService) {
        this.scheduler = scheduler;
        this.reportService = reportService;
    }

    @GetMapping("/reports")
    @PreAuthorize("hasRole('ADMIN')")
    public List<CharacterReportResponse> reports() {
        return reportService.findAll().stream().map(CharacterReportResponse::from).toList();
    }

    @PostMapping("/jobs/{group}/{name}/run")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Map<String, String> runNow(@PathVariable String group, @PathVariable String name) {
        JobKey key = JobKey.jobKey(name, group);
        try {
            if (!scheduler.checkExists(key)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Завдання не знайдено: " + group + "." + name);
            }
            scheduler.triggerJob(key);
        } catch (SchedulerException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Не вдалося запустити завдання", e);
        }
        return Map.of("job", group + "." + name, "status", "triggered");
    }
}
