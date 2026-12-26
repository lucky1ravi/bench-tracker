package com.wissen.product.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.wissen.product.web.AppException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;

class PasswordWorkTest {

    private final PasswordWork work =
            new PasswordWork(Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8(), 50);

    @Test
    void withAllPlacesTakenATryIsToldThatTheAppIsBusy() throws Exception {
        CountDownLatch taken = new CountDownLatch(4);
        CountDownLatch done = new CountDownLatch(1);
        try (ExecutorService others = Executors.newFixedThreadPool(4)) {
            for (int place = 0; place < 4; place++) {
                others.submit(() -> work.calculate(() -> {
                    taken.countDown();
                    await(done);
                    return null;
                }));
            }
            await(taken);

            assertThatThrownBy(() -> work.calculate(() -> "fifth"))
                    .isInstanceOfSatisfying(AppException.class,
                            busy -> assertThat(busy.getCode()).isEqualTo("BUSY"));
            done.countDown();
        }
        assertThat(work.calculate(() -> "after")).isEqualTo("after");
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException stopped) {
            throw new IllegalStateException(stopped);
        }
    }
}
