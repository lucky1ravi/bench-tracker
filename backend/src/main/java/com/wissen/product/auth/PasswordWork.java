package com.wissen.product.auth;

import com.wissen.product.web.AppException;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Every password calculation goes through here. It is slow on purpose, so only a few run
 * at once and a few more wait for a moment; the rest are told to try again. Call it
 * before a transaction starts, never inside one.
 */
@Component
public class PasswordWork {

    private static final int AT_ONCE = 4;
    private static final int WAITING = 50;
    private static final long WAIT_MILLIS = 2000;

    private final PasswordEncoder passwords;
    // Fair, so that a newcomer doesn't get in before those who wait.
    private final Semaphore places = new Semaphore(AT_ONCE, true);
    private final AtomicInteger waiting = new AtomicInteger();
    private final long waitMillis;

    @Autowired
    public PasswordWork(PasswordEncoder passwords) {
        this(passwords, WAIT_MILLIS);
    }

    PasswordWork(PasswordEncoder passwords, long waitMillis) {
        this.passwords = passwords;
        this.waitMillis = waitMillis;
    }

    public String encode(String password) {
        return calculate(() -> passwords.encode(password));
    }

    public boolean matches(String password, String hash) {
        return calculate(() -> passwords.matches(password, hash));
    }

    <T> T calculate(Supplier<T> work) {
        takePlace();
        try {
            return work.get();
        } finally {
            places.release();
        }
    }

    private void takePlace() {
        try {
            if (places.tryAcquire(0, TimeUnit.MILLISECONDS)) {
                return;
            }
            try {
                if (waiting.incrementAndGet() <= WAITING
                        && places.tryAcquire(waitMillis, TimeUnit.MILLISECONDS)) {
                    return;
                }
            } finally {
                waiting.decrementAndGet();
            }
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
        }
        throw new AppException(HttpStatus.SERVICE_UNAVAILABLE, "BUSY",
                "The app is busy. Please try again in a moment.");
    }
}
