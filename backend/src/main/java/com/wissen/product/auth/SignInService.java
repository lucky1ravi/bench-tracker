package com.wissen.product.auth;

import com.wissen.product.account.Account;
import com.wissen.product.account.AccountRepository;
import com.wissen.product.account.RecoveryCodeRepository;
import com.wissen.product.account.PasswordRules;
import com.wissen.product.data.CompanyScope;
import com.wissen.product.history.History;
import com.wissen.product.web.AppException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.function.Function;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Signing in: password, then the code from an authenticator app, or a recovery code when
 * the phone is lost. A password set by someone else is replaced after that code, or before
 * the authenticator is set up. Too many wrong tries lock the account for a while.
 */
@Slf4j
@Service
public class SignInService {

    public enum Next {
        NEW_PASSWORD,
        SET_UP_CODE,
        CODE
    }

    public record Setup(String secret, String address) {
    }

    private static final int TRIES = 5;
    private static final Duration LOCKED_FOR = Duration.ofMinutes(15);
    private static final String REFUSED = 
            "Sign-in failed. Check your details, or try again in 15 minutes.";

    private final CompanyScope scope;
    private final AccountRepository accounts;
    private final RecoveryCodeRepository recoveryCodes;
    private final History history;
    private final PasswordWork passwordWork;
    private final SecretCipher cipher;
    private final Clock clock = Clock.systemUTC();
    // What the authenticator app shows next to the code.
    private final String product;
    // Checked for unknown addresses too, so that the time taken tells nothing.
    private final String nobody;

    public SignInService(CompanyScope scope, AccountRepository accounts,
            RecoveryCodeRepository recoveryCodes, History history,
            PasswordEncoder passwords, PasswordWork passwordWork, SecretCipher cipher,
            @Value("${spring.application.name}") String product) {
        this.scope = scope;
        this.accounts = accounts;
        this.recoveryCodes = recoveryCodes;
        this.history = history;
        this.passwordWork = passwordWork;
        this.cipher = cipher;
        this.product = URLEncoder.encode(product, StandardCharsets.UTF_8).replace("+", "%20");
        this.nobody = passwords.encode(UUID.randomUUID().toString());
    }

    public Account checkPassword(String email, String password) {
        String address = email.strip().toLowerCase(Locale.ROOT);
        Optional<Account> found = accounts.companyOfEmail(address)
                .flatMap(company -> scope.call(company, () -> accounts.byEmail(address)));
        // Unknown, locked and switched-off accounts cost one calculation too.
        boolean right = passwordWork.matches(password, found.map(Account::passwordHash).orElse(nobody));
        Account seen = found.orElseThrow(() -> refused("an unknown account"));
        return underLock(seen, account -> {
            // The calculation was about old data, so it counts for nothing.
            if (!account.email().equals(address) || !account.passwordHash().equals(seen.passwordHash())) {
                return "a changed account";
            }
            if (!right) {
                countFailure(account);
                return "a wrong password";
            }
            return account.active() ? null : "a switched-off account";
        });
    }

    /** Saves the person's own password, unless the temporary one was changed meanwhile. */
    public Account changePassword(Account seen, String newPassword) {
        PasswordRules.check(newPassword);
        if (passwordWork.matches(newPassword, seen.passwordHash())) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Choose a different password.");
        }
        String hash = passwordWork.encode(newPassword);
        return scope.call(seen.companyId(), () -> {
            Account now = accounts.lockById(seen.id()).orElseThrow();
            // Wrong tries elsewhere may have locked the account since the code was accepted.
            if (now.isLocked(clock.instant())) {
                throw refused("a locked account " + seen.id());
            }
            unchanged(seen, now);
            accounts.setPassword(seen.id(), hash);
            Account account = accounts.byId(seen.id()).orElseThrow();
            history.add(account.companyId(), account.asWho(), account.asSubject(), "Password",
                    null, "Password changed");
            return account;
        });
    }

    /** A new key for an authenticator app. Nothing is saved until a code from it arrives. */
    public Setup newSecondFactor(Account account) {
        String secret = Totp.newSecret();
        String address = "otpauth://totp/%s:%s?secret=%s&issuer=%s"
                .formatted(product, account.email(), secret, product);
        return new Setup(secret, address);
    }

    /** Saves the new key once it has given a right code, and returns new recovery codes. */
    public List<String> confirmSecondFactor(Account seen, String secret, String code) {
        List<String> codes = RecoveryCodes.fresh();
        underLock(seen, account -> {
            unchanged(seen, account);
            // A new key has no used time step yet.
            OptionalLong step = Totp.accept(secret, code, clock.instant(), 0);
            // Not counted: the key is on this person's screen, so there is nothing to guess.
            if (step.isEmpty()) {
                throw new AppException(HttpStatus.BAD_REQUEST,
                        "That code is wrong. Enter the one your app shows now.");
            }
            accounts.setSecondFactorSecret(account.id(), cipher.lock(secret));
            accounts.acceptSecondFactor(account.id(), step.getAsLong());
            recoveryCodes.replace(account.companyId(), account.id(),
                    codes.stream().map(RecoveryCodes::hash).toList());
            history.add(account.companyId(), account.asWho(), account.asSubject(), "Authenticator",
                    "Not set up", "Set up");
            return null;
        });
        return codes;
    }

    public void checkCode(Account seen, String code) {
        if (seen.secondFactorSecret() == null) {
            throw refused("a code for account " + seen.id());
        }
        String secret = cipher.open(seen.secondFactorSecret());
        underLock(seen, account -> {
            unchanged(seen, account);
            // The last used step is read under the lock, so that no code works twice.
            OptionalLong step = Totp.accept(secret, code, clock.instant(), account.secondFactorLastStep());
            if (step.isEmpty()) {
                countFailure(account);
                return "a wrong code";
            }
            accounts.acceptSecondFactor(account.id(), step.getAsLong());
            return null;
        });
    }

    /** Uses up one recovery code in place of the authenticator's, which stays as it is. */
    public void useRecoveryCode(Account seen, String code) {
        underLock(seen, account -> {
            unchanged(seen, account);
            if (!recoveryCodes.use(account.id(), RecoveryCodes.hash(code))) {
                countFailure(account);
                return "a wrong recovery code";
            }
            accounts.clearFailures(account.id());
            return null;
        });
        log.info("Recovery code used: account {}", seen.id());
    }

    // Sign-ins are not changes: they go to the program log, not to the change log.
    void signedIn(Account account) {
        log.info("Signed in: account {}", account.id());
    }

    /** The account as it is now, or nothing when it was switched off in the meantime. */
    public Optional<Account> current(UUID company, UUID id) {
        return scope.call(company, () -> accounts.byId(id).filter(Account::active));
    }

    /**
     * One short transaction with the user's row locked, so that tries at the same moment
     * all count. The check returns why it refuses, or null. A refusal is thrown only after
     * the commit, so that the count and the lock stay.
     */
    private Account underLock(Account seen, Function<Account, String> check) {
        Decision decision = scope.call(seen.companyId(), () -> {
            Account account = accounts.lockById(seen.id()).orElseThrow();
            // Tries during a lock are not counted.
            return new Decision(account,
                    account.isLocked(clock.instant()) ? "a locked account" : check.apply(account));
        });
        if (decision.refusal() != null) {
            throw refused(decision.refusal() + " " + seen.id());
        }
        return decision.account();
    }

    private record Decision(Account account, String refusal) {
    }

    /** A half-finished sign-in ends when the account changed since its password was accepted. */
    private static void unchanged(Account seen, Account now) {
        if (!now.active() || now.signInResets() != seen.signInResets()
                || !now.passwordHash().equals(seen.passwordHash())
                || !Objects.equals(now.secondFactorSecret(), seen.secondFactorSecret())) {
            throw startAgain();
        }
    }

    static AppException startAgain() {
        return new AppException(HttpStatus.UNAUTHORIZED, "Sign in with your password again.");
    }

    private void countFailure(Account account) {
        int failures = account.failedSignIns() + 1;
        Instant until = failures >= TRIES ? clock.instant().plus(LOCKED_FOR) : null;
        // After a lock, counting starts again.
        accounts.recordFailure(account.id(), until == null ? failures : 0, until);
        if (until != null) {
            history.add(account.companyId(), History.Who.SYSTEM, account.asSubject(), "Account",
                    "Open", "Locked for " + LOCKED_FOR.toMinutes() + " minutes");
        }
    }

    private AppException refused(String what) {
        log.warn("Sign-in refused: {}", what);
        return new AppException(HttpStatus.UNAUTHORIZED, "SIGN_IN_FAILED", REFUSED);
    }
}
