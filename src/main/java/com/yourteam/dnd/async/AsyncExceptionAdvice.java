package com.yourteam.dnd.async;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Явне рішення для переповнення виконавця: відповідь 503 із зрозумілим повідомленням
 * «спробуйте пізніше» і заголовком Retry-After, а не випадкова помилка 500.
 */
@RestControllerAdvice
public class AsyncExceptionAdvice {

    private static final Logger log = LoggerFactory.getLogger(AsyncExceptionAdvice.class);

    @ExceptionHandler(TaskRejectedException.class)
    public ResponseEntity<ProblemDetail> handleTaskRejected(TaskRejectedException ex) {
        log.warn("Пул асинхронних завдань переповнено: {}", ex.getMessage());
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.SERVICE_UNAVAILABLE, "Сервер зараз перевантажений, спробуйте пізніше");
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .header(HttpHeaders.RETRY_AFTER, "5")
                .body(problem);
    }
}
