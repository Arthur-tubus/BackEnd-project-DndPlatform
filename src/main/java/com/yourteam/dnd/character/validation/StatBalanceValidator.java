package com.yourteam.dnd.character.validation;

import com.yourteam.dnd.character.CharacterRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public class StatBalanceValidator implements ConstraintValidator<ValidStatBalance, CharacterRequest> {

    /** Мінімум основної характеристики у відсотках від найбільшої. */
    static final int MIN_PERCENT_OF_HIGHEST = 30;

    private record Stat(String property, String label, int value) {
    }

    @Override
    public boolean isValid(CharacterRequest request, ConstraintValidatorContext context) {
        if (request == null) {
            return true; // відсутність об'єкта перевіряє @NotNull, а не це правило
        }

        int highest = IntStream.of(request.strength(), request.dexterity(), request.constitution(),
                request.intelligence(), request.wisdom(), request.charisma()).max().orElse(0);
        // округлення вгору без дробових чисел: 30% від 16 це 4,8, тобто мінімум 5
        int required = (highest * MIN_PERCENT_OF_HIGHEST + 99) / 100;

        List<Stat> tooLow = Stream.of(
                        new Stat("strength", "Сила", request.strength()),
                        new Stat("dexterity", "Спритність", request.dexterity()),
                        new Stat("constitution", "Витривалість", request.constitution()),
                        new Stat("intelligence", "Інтелект", request.intelligence()))
                .filter(stat -> stat.value() < required)
                .toList();

        if (tooLow.isEmpty()) {
            return true;
        }

        context.disableDefaultConstraintViolation();
        for (Stat stat : tooLow) {
            context.buildConstraintViolationWithTemplate(
                            stat.label() + " (" + stat.value() + ") нижча за " + MIN_PERCENT_OF_HIGHEST
                                    + "% від найбільшої характеристики (" + highest + "): мінімум " + required)
                    .addPropertyNode(stat.property())
                    .addConstraintViolation();
        }
        return false;
    }
}
