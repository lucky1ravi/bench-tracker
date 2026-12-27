package com.wissen.product.web;

import java.util.List;
import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Input that can't be taken: every problem at once, in the order of the form. */
@Getter
public class InputException extends AppException {

    private final transient List<String> errors;

    public InputException(List<String> errors) {
        super(HttpStatus.BAD_REQUEST, errors.getFirst());
        this.errors = List.copyOf(errors);
    }
}
