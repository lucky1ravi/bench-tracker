package com.wissen.product.account;

import com.wissen.product.web.AppException;
import org.springframework.http.HttpStatus;

/** Long passwords, without rules about which signs they need (NIST SP 800-63B). */
public final class PasswordRules {

    private static final int SHORTEST = 12;
    private static final int LONGEST = 128;

    private PasswordRules() {
    }

    public static void check(String password) {
        int length = password == null ? 0 : password.codePointCount(0, password.length());
        if (length < SHORTEST || length > LONGEST) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Use a password of 12 to 128 characters.");
        }
    }
}
