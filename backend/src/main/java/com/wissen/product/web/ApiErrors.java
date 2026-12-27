package com.wissen.product.web;

import java.sql.SQLException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** One shape for every error (RFC 9457). Nothing about the inside of the app gets out. */
@Slf4j
@RestControllerAdvice
public class ApiErrors extends ResponseEntityExceptionHandler {

    @ExceptionHandler(AppException.class)
    ProblemDetail known(AppException problem) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(problem.getStatus(), problem.getMessage());
        if (problem.getCode() != null) {
            detail.setProperty("code", problem.getCode());
        }
        if (problem instanceof InputException input) {
            detail.setProperty("errors", input.getErrors());
        }
        return detail;
    }

    @ExceptionHandler({DataAccessException.class, TransactionException.class})
    ProblemDetail databaseFailed(RuntimeException problem) {
        // Without the messages: the database repeats stored values in them.
        Throwable cause = problem;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        String state = cause instanceof SQLException sql ? sql.getSQLState() : "none";
        RuntimeException trace = new RuntimeException(cause.getClass().getName());
        trace.setStackTrace(problem.getStackTrace());
        log.error("A database call failed: {}, SQL state {}", problem.getClass().getName(), state, trace);
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
                "The server could not do that. Try again.");
    }
}
