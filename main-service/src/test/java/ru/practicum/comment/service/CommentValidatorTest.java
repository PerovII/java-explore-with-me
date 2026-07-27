package ru.practicum.comment.service;

import org.junit.jupiter.api.Test;
import ru.practicum.exception.BadRequestException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CommentValidatorTest {
    private final CommentValidator commentValidator = new CommentValidator();

    @Test
    void normalizeTextShouldCountLengthAfterTrim() {
        String text = " " + "a".repeat(2000) + " ";

        assertEquals(2000, commentValidator.normalizeText(text).length());
    }

    @Test
    void normalizeTextShouldRejectMoreThanTwoThousandCharactersAfterTrim() {
        String text = "a".repeat(2001);

        assertThrows(BadRequestException.class, () -> commentValidator.normalizeText(text));
    }
}
