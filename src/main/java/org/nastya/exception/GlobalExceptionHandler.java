package org.nastya.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.concurrent.RejectedExecutionException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RejectedExecutionException.class)
    public ResponseEntity<String> handleRejectedExecution() {

        return ResponseEntity
                .status(HttpStatus.TOO_MANY_REQUESTS)
                .body("Thread pool is full and queue is exhausted. Try again later.");
    }
}