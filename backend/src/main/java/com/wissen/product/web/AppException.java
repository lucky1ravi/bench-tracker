package com.wissen.product.web;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** A problem that the person who asked can be told about. */
@Getter
public class AppException extends RuntimeException {

    private final HttpStatus status;

    /** A fixed word for programs, such as EMAIL_IN_USE. May be null. */
    private final String code;

    public AppException(HttpStatus status, String message) {
        this(status, null, message);
    }

    public AppException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }
}
