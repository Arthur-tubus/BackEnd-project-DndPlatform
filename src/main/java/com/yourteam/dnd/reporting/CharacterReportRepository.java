package com.yourteam.dnd.reporting;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CharacterReportRepository extends JpaRepository<CharacterReport, Long> {

    Optional<CharacterReport> findByReportTypeAndPeriodEnd(String reportType, LocalDate periodEnd);

    List<CharacterReport> findAllByOrderByPeriodEndDescReportTypeAsc();

    @Modifying
    @Query("delete from CharacterReport r where r.periodEnd < :cutoff")
    int deleteOlderThan(@Param("cutoff") LocalDate cutoff);

    @Query("select count(c) from DndCharacter c where c.createdAt >= :from")
    long countCharactersCreatedSince(@Param("from") LocalDateTime from);

    @Query("select c.characterClass.name from DndCharacter c where c.createdAt >= :from "
            + "group by c.characterClass.name order by count(c) desc, c.characterClass.name asc")
    List<String> classNamesByPopularitySince(@Param("from") LocalDateTime from);
}
