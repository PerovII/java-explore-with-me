package ru.practicum.exception;

import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import ru.practicum.common.DateTimeUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;

@Slf4j
@RestControllerAdvice
public class ErrorHandler {
    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiError handleNotFound(NotFoundException exception) {
        log.warn("Объект не найден: {}", exception.getMessage());
        return buildError(HttpStatus.NOT_FOUND, "Запрошенный объект не найден", exception.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiError handleConflict(ConflictException exception) {
        log.warn("Конфликт данных: {}", exception.getMessage());
        return buildError(HttpStatus.CONFLICT, "Нарушение ограничений целостности", exception.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiError handleDataIntegrityViolation(DataIntegrityViolationException exception) {
        log.warn("Конфликт ограничений базы данных: {}", exception.getMessage());
        return buildError(
                HttpStatus.CONFLICT,
                "Нарушение ограничений целостности",
                "Операция нарушает ограничения базы данных"
        );
    }

    @ExceptionHandler({
            BadRequestException.class,
            ConstraintViolationException.class,
            DateTimeParseException.class,
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class
    })
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleBadRequest(Exception exception) {
        log.warn("Некорректный запрос: {}", exception.getMessage());
        return buildError(HttpStatus.BAD_REQUEST, "Некорректный запрос", exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleValidation(MethodArgumentNotValidException exception) {
        List<String> errors = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .toList();
        String message = errors.isEmpty() ? "Ошибка валидации данных запроса" : errors.get(0);
        log.warn("Ошибка валидации данных запроса: {}", message);
        return new ApiError(
                errors,
                message,
                "Ошибка валидации данных запроса",
                HttpStatus.BAD_REQUEST.name(),
                DateTimeUtils.format(LocalDateTime.now())
        );
    }

    @ExceptionHandler(Throwable.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ApiError handleThrowable(Throwable exception) {
        log.error("Непредвиденная ошибка", exception);
        return buildError(HttpStatus.INTERNAL_SERVER_ERROR, "Непредвиденная ошибка", exception.getMessage());
    }

    private ApiError buildError(HttpStatus status, String reason, String message) {
        return new ApiError(
                List.of(message),
                message,
                reason,
                status.name(),
                DateTimeUtils.format(LocalDateTime.now())
        );
    }
}
