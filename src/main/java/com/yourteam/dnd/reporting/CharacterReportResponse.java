package com.yourteam.dnd.reporting;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record CharacterReportResponse(String reportType, LocalDate periodEnd, int windowDays,
                                      long newCharacters, String topClass, LocalDateTime generatedAt) {

    public static CharacterReportResponse from(CharacterReport report) {
        return new CharacterReportResponse(report.getReportType(), report.getPeriodEnd(), report.getWindowDays(),
                report.getNewCharacters(), report.getTopClass(), report.getGeneratedAt());
    }
}
