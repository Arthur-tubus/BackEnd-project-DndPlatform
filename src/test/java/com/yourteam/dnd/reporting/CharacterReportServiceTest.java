package com.yourteam.dnd.reporting;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CharacterReportServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-03-10T12:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate TODAY = LocalDate.of(2026, 3, 10);

    @Mock private CharacterReportRepository repository;

    private CharacterReportService service;

    @BeforeEach
    void setUp() {
        service = new CharacterReportService(repository, CLOCK);
    }

    // ---------- generate ----------

    @Test
    void generate_noReportForToday_savesReportWithCountTopClassAndPeriod() {
        // Arrange
        when(repository.findByReportTypeAndPeriodEnd("DAILY", TODAY)).thenReturn(Optional.empty());
        when(repository.countCharactersCreatedSince(any())).thenReturn(5L);
        when(repository.classNamesByPopularitySince(any())).thenReturn(List.of("Fighter", "Wizard"));
        when(repository.save(any(CharacterReport.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        CharacterReport result = service.generate("DAILY", 1, true);

        // Assert
        ArgumentCaptor<CharacterReport> saved = ArgumentCaptor.forClass(CharacterReport.class);
        verify(repository).save(saved.capture());
        CharacterReport report = saved.getValue();
        assertThat(report.getReportType()).isEqualTo("DAILY");
        assertThat(report.getPeriodEnd()).isEqualTo(TODAY);
        assertThat(report.getWindowDays()).isEqualTo(1);
        assertThat(report.getNewCharacters()).isEqualTo(5);
        assertThat(report.getTopClass()).isEqualTo("Fighter");
        assertThat(report.getGeneratedAt()).isEqualTo(LocalDateTime.of(2026, 3, 10, 12, 0));
        assertThat(result).isSameAs(report);
    }

    @Test
    void generate_windowOfSevenDays_countsCharactersFromSevenDaysBack() {
        // Arrange
        when(repository.findByReportTypeAndPeriodEnd("WEEKLY", TODAY)).thenReturn(Optional.empty());
        when(repository.countCharactersCreatedSince(any())).thenReturn(0L);
        when(repository.classNamesByPopularitySince(any())).thenReturn(List.of());
        when(repository.save(any(CharacterReport.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        service.generate("WEEKLY", 7, true);

        // Assert
        ArgumentCaptor<LocalDateTime> from = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(repository).countCharactersCreatedSince(from.capture());
        assertThat(from.getValue()).isEqualTo(
                LocalDateTime.ofInstant(Instant.parse("2026-03-03T12:00:00Z"), ZoneId.systemDefault()));
    }

    @Test
    void generate_topClassNotRequested_doesNotQueryTopClass() {
        // Arrange
        when(repository.findByReportTypeAndPeriodEnd("DAILY", TODAY)).thenReturn(Optional.empty());
        when(repository.countCharactersCreatedSince(any())).thenReturn(2L);
        when(repository.save(any(CharacterReport.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        CharacterReport result = service.generate("DAILY", 1, false);

        // Assert
        assertThat(result.getTopClass()).isNull();
        verify(repository, never()).classNamesByPopularitySince(any());
    }

    @Test
    void generate_noCharactersInWindow_savesZeroCountAndNoTopClass() {
        // Arrange
        when(repository.findByReportTypeAndPeriodEnd("DAILY", TODAY)).thenReturn(Optional.empty());
        when(repository.countCharactersCreatedSince(any())).thenReturn(0L);
        when(repository.classNamesByPopularitySince(any())).thenReturn(List.of());
        when(repository.save(any(CharacterReport.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        CharacterReport result = service.generate("DAILY", 1, true);

        // Assert
        assertThat(result.getNewCharacters()).isZero();
        assertThat(result.getTopClass()).isNull();
    }

    @Test
    void generate_reportAlreadyExists_returnsExistingWithoutSavingOrRecounting() {
        // Arrange
        CharacterReport existing = new CharacterReport();
        existing.setReportType("DAILY");
        existing.setPeriodEnd(TODAY);
        when(repository.findByReportTypeAndPeriodEnd("DAILY", TODAY)).thenReturn(Optional.of(existing));

        // Act
        CharacterReport result = service.generate("DAILY", 1, true);

        // Assert
        assertThat(result).isSameAs(existing);
        verify(repository, never()).save(any());
        verify(repository, never()).countCharactersCreatedSince(any());
    }

    @Test
    void generate_runTwiceInARow_secondRunChangesNothing() {
        // Arrange: репозиторій, який справді пам'ятає збережене
        Map<String, CharacterReport> store = new HashMap<>();
        when(repository.findByReportTypeAndPeriodEnd(anyString(), any())).thenAnswer(inv ->
                Optional.ofNullable(store.get(inv.getArgument(0) + "|" + inv.getArgument(1))));
        when(repository.countCharactersCreatedSince(any())).thenReturn(5L);
        when(repository.classNamesByPopularitySince(any())).thenReturn(List.of("Fighter"));
        when(repository.save(any(CharacterReport.class))).thenAnswer(inv -> {
            CharacterReport report = inv.getArgument(0);
            store.put(report.getReportType() + "|" + report.getPeriodEnd(), report);
            return report;
        });

        // Act
        CharacterReport first = service.generate("DAILY", 1, true);
        CharacterReport second = service.generate("DAILY", 1, true);

        // Assert
        assertThat(second).isSameAs(first);
        assertThat(store).hasSize(1);
        verify(repository, times(1)).save(any(CharacterReport.class));
        verify(repository, times(1)).countCharactersCreatedSince(any());
    }

    @Test
    void generate_windowBelowOne_throwsIllegalArgumentAndTouchesNothing() {
        assertThatThrownBy(() -> service.generate("DAILY", 0, true))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("windowDays");
        verifyNoInteractions(repository);
    }

    @Test
    void generate_blankReportType_throwsIllegalArgumentAndTouchesNothing() {
        assertThatThrownBy(() -> service.generate("  ", 1, true))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("reportType");
        verifyNoInteractions(repository);
    }

    // ---------- deleteOlderThan ----------

    @Test
    void deleteOlderThan_validRetention_deletesWithCutoffAndReturnsCount() {
        // Arrange
        when(repository.deleteOlderThan(TODAY.minusDays(90))).thenReturn(4);

        // Act
        int deleted = service.deleteOlderThan(90);

        // Assert
        assertThat(deleted).isEqualTo(4);
        verify(repository).deleteOlderThan(LocalDate.of(2025, 12, 10));
    }

    @Test
    void deleteOlderThan_nothingToDelete_returnsZero() {
        // Arrange
        when(repository.deleteOlderThan(TODAY.minusDays(30))).thenReturn(0);

        // Act
        int deleted = service.deleteOlderThan(30);

        // Assert
        assertThat(deleted).isZero();
    }

    @Test
    void deleteOlderThan_retentionBelowOne_throwsAndDeletesNothing() {
        assertThatThrownBy(() -> service.deleteOlderThan(0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("retentionDays");
        verifyNoInteractions(repository);
    }

    // ---------- findAll ----------

    @Test
    void findAll_reportsExist_returnsRepositoryOrder() {
        // Arrange
        CharacterReport report = new CharacterReport();
        when(repository.findAllByOrderByPeriodEndDescReportTypeAsc()).thenReturn(List.of(report));

        // Act
        List<CharacterReport> result = service.findAll();

        // Assert
        assertThat(result).containsExactly(report);
    }
}
