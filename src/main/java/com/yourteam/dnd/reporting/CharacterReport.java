package com.yourteam.dnd.reporting;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Знімок статистики: скільки нових персонажів з'явилося за період. Унікальний за (тип звіту, кінець періоду). */
@Entity
@Table(name = "character_report")
@Getter
@Setter
@NoArgsConstructor
public class CharacterReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "report_type", nullable = false, length = 20)
    private String reportType;

    @Column(name = "period_end", nullable = false)
    private LocalDate periodEnd;

    @Column(name = "window_days", nullable = false)
    private int windowDays;

    @Column(name = "new_characters", nullable = false)
    private long newCharacters;

    @Column(name = "top_class", length = 100)
    private String topClass;

    @Column(name = "generated_at", nullable = false)
    private LocalDateTime generatedAt;
}
