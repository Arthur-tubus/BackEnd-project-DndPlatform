package com.yourteam.dnd.reporting;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

/**
 * Уся бізнес-логіка завдань Quartz. Межа транзакції проходить на рівні методів сервісу.
 * Обидва методи ідемпотентні: повторний запуск одразу після першого нічого не змінює.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CharacterReportService {

    private final CharacterReportRepository repository;
    private final Clock clock;

    /**
     * Формує звіт про нових персонажів за останні windowDays діб. Якщо звіт цього типу за сьогодні вже є,
     * повертає його без змін (повторний запуск безпечний).
     */
    @Transactional
    public CharacterReport generate(String reportType, int windowDays, boolean includeTopClass) {
        if (reportType == null || reportType.isBlank()) {
            throw new IllegalArgumentException("reportType не може бути порожнім");
        }
        if (windowDays < 1) {
            throw new IllegalArgumentException("windowDays має бути не менше 1, а не " + windowDays);
        }

        LocalDate periodEnd = LocalDate.now(clock);
        Optional<CharacterReport> existing = repository.findByReportTypeAndPeriodEnd(reportType, periodEnd);
        if (existing.isPresent()) {
            log.info("Звіт {} за {} уже існує, повторний запуск нічого не змінює", reportType, periodEnd);
            return existing.get();
        }

        LocalDateTime from = LocalDateTime.ofInstant(
                clock.instant().minus(windowDays, ChronoUnit.DAYS), ZoneId.systemDefault());

        CharacterReport report = new CharacterReport();
        report.setReportType(reportType);
        report.setPeriodEnd(periodEnd);
        report.setWindowDays(windowDays);
        report.setNewCharacters(repository.countCharactersCreatedSince(from));
        if (includeTopClass) {
            report.setTopClass(repository.classNamesByPopularitySince(from).stream().findFirst().orElse(null));
        }
        report.setGeneratedAt(LocalDateTime.now(clock));

        CharacterReport saved = repository.save(report);
        log.info("Звіт {} за {} створено: нових персонажів {}", reportType, periodEnd, saved.getNewCharacters());
        return saved;
    }

    /** Видаляє звіти, старші за retentionDays діб. Повторний запуск нічого не знайде й не змінить. */
    @Transactional
    public int deleteOlderThan(int retentionDays) {
        if (retentionDays < 1) {
            throw new IllegalArgumentException("retentionDays має бути не менше 1, а не " + retentionDays);
        }
        LocalDate cutoff = LocalDate.now(clock).minusDays(retentionDays);
        return repository.deleteOlderThan(cutoff);
    }

    @Transactional(readOnly = true)
    public List<CharacterReport> findAll() {
        return repository.findAllByOrderByPeriodEndDescReportTypeAsc();
    }
}
