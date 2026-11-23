package com.yourteam.dnd.character.validation;

import com.yourteam.dnd.character.CharacterRequest;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Валідатор шукає сам Bean Validation: ми не створюємо StatBalanceValidator вручну. */
class StatBalanceValidatorTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void createValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeFactory() {
        factory.close();
    }

    // ---------- AC1: анотація на рівні класу з @Constraint(validatedBy = ...) ----------

    @Test
    void constraintAnnotation_declaresValidatorClass_soBeanValidationFindsItItself() {
        // Arrange + Act
        Constraint constraint = ValidStatBalance.class.getAnnotation(Constraint.class);

        // Assert
        assertThat(constraint).isNotNull();
        assertThat(constraint.validatedBy()).containsExactly(StatBalanceValidator.class);
    }

    @Test
    void characterRequest_isAnnotatedOnClassLevel() {
        // Arrange + Act
        boolean annotated = CharacterRequest.class.isAnnotationPresent(ValidStatBalance.class);

        // Assert
        assertThat(annotated).isTrue();
    }

    // ---------- AC2: коректні дані ----------

    @Test
    void validate_balancedStats_hasNoViolations() {
        // Arrange (найбільша 16, мінімум 5, найменша основна 10)
        CharacterRequest request = request(16, 12, 15, 10, 11, 9);

        // Act
        List<ConstraintViolation<CharacterRequest>> violations = balanceViolations(request);

        // Assert
        assertThat(violations).isEmpty();
    }

    @Test
    void validate_statExactlyAtThirtyPercent_hasNoViolations() {
        // Arrange (найбільша 30, мінімум рівно 9)
        CharacterRequest request = request(30, 9, 9, 9, 10, 10);

        // Act
        List<ConstraintViolation<CharacterRequest>> violations = balanceViolations(request);

        // Assert
        assertThat(violations).isEmpty();
    }

    @Test
    void validate_wisdomAndCharismaBelowThreshold_areNotChecked() {
        // Arrange (найбільша 30, мудрість і харизма по 1, це дозволено)
        CharacterRequest request = request(30, 10, 10, 10, 1, 1);

        // Act
        List<ConstraintViolation<CharacterRequest>> violations = balanceViolations(request);

        // Assert
        assertThat(violations).isEmpty();
    }

    @Test
    void validate_highestStatIsWisdomAndOthersAtThreshold_hasNoViolations() {
        // Arrange (найбільша може бути й серед невалідованих: мудрість 30, мінімум 9)
        CharacterRequest request = request(9, 9, 9, 9, 30, 10);

        // Act
        List<ConstraintViolation<CharacterRequest>> violations = balanceViolations(request);

        // Assert
        assertThat(violations).isEmpty();
    }

    // ---------- AC3: порушення правила ----------

    @Test
    void validate_statOneBelowThreshold_reportsViolationOnThatPropertyWithClearMessage() {
        // Arrange (найбільша 30, мінімум 9, витривалість 8)
        CharacterRequest request = request(30, 12, 8, 10, 10, 10);

        // Act
        List<ConstraintViolation<CharacterRequest>> violations = balanceViolations(request);

        // Assert
        assertThat(violations).hasSize(1);
        ConstraintViolation<CharacterRequest> violation = violations.get(0);
        assertThat(violation.getPropertyPath().toString()).isEqualTo("constitution");
        assertThat(violation.getMessage())
                .contains("Витривалість")
                .contains("(8)")
                .contains("(30)")
                .contains("мінімум 9");
    }

    @Test
    void validate_severalStatsTooLow_reportsEachOfThem() {
        // Arrange (найбільша сила 30, мінімум 9, інші основні по 5)
        CharacterRequest request = request(30, 5, 5, 5, 5, 5);

        // Act
        List<ConstraintViolation<CharacterRequest>> violations = balanceViolations(request);

        // Assert
        assertThat(violations).extracting(v -> v.getPropertyPath().toString())
                .containsExactlyInAnyOrder("dexterity", "constitution", "intelligence");
    }

    @Test
    void validate_highestStatIsWisdomAndOthersTooLow_thresholdUsesWisdom() {
        // Arrange (мудрість 30 задає мінімум 9, чотири основні по 8)
        CharacterRequest request = request(8, 8, 8, 8, 30, 10);

        // Act
        List<ConstraintViolation<CharacterRequest>> violations = balanceViolations(request);

        // Assert
        assertThat(violations).extracting(v -> v.getPropertyPath().toString())
                .containsExactlyInAnyOrder("strength", "dexterity", "constitution", "intelligence");
    }

    // ---------- helpers ----------

    private static CharacterRequest request(int str, int dex, int con, int intel, int wis, int cha) {
        return new CharacterRequest("Thorin", 5, 1L, 2L, str, dex, con, intel, wis, cha, 10, "Test");
    }

    /** Лише порушення нашого правила, без інших constraint-ів DTO. */
    private static List<ConstraintViolation<CharacterRequest>> balanceViolations(CharacterRequest request) {
        return validator.validate(request).stream()
                .filter(v -> v.getConstraintDescriptor().getAnnotation() instanceof ValidStatBalance)
                .toList();
    }
}
