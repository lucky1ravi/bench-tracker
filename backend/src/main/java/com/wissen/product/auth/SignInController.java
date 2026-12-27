package com.wissen.product.auth;

import com.wissen.product.account.Account;
import com.wissen.product.config.ProductProperties;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sign-in")
@RequiredArgsConstructor
public class SignInController {

    /**
     * Between the password and the code, a person isn't signed in yet. A new key waits
     * here until it has given a right code.
     */
    record Pending(UUID companyId, UUID id, SignInService.Next next, Instant until, String newSecret,
            Proof proof, boolean newPasswordDue) implements Serializable {

        @Override
        public String toString() {
            return "Pending[next=" + next + "]";
        }
    }

    /** The account as it was when the password was accepted. */
    record Proof(String passwordHash, int signInResets, String secondFactorSecret)
            implements Serializable {

        @Override
        public String toString() {
            return "Proof[]";
        }
    }

    record Credentials(@NotBlank @Size(max = 254) String email, @NotBlank @Size(max = 256) String password) {

        @Override
        public String toString() {
            return "Credentials[]";
        }
    }

    record NewPassword(@NotBlank @Size(max = 256) String password) {

        @Override
        public String toString() {
            return "NewPassword[]";
        }
    }

    record Code(@NotBlank @Pattern(regexp = "[0-9]{6}") String code) {
    }

    record Recovery(@NotBlank @Size(max = 100) String code) {
    }

    /** A half-finished sign-in as it was checked, with its account. */
    private record Waiting(Pending pending, Account account) {
    }

    record Step(SignInService.Next next) {
    }

    /** What the sign-in screen offers, and the step that a company sign-in left open. */
    record Options(boolean passwordReset, boolean companySignIn, SignInService.Next next) {
    }

    /**
     * New recovery codes are shown once, right after a phone was set up. A next step means
     * that the person isn't signed in yet.
     */
    record SignedIn(List<String> recoveryCodes, SignInService.Next next) {
    }

    private static final String PENDING = "pending-sign-in";
    private static final long MINUTES_TO_FINISH = 10;

    private final SignInService signIn;
    private final SignedInSessions sessions;
    private final PasswordReset passwordReset;
    private final ProductProperties settings;

    @GetMapping("/options")
    Options options(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object stored = session == null ? null : session.getAttribute(PENDING);
        SignInService.Next next = stored instanceof Pending pending && pending.until().isAfter(Instant.now())
                ? pending.next()
                : null;
        return new Options(passwordReset.isSetUp(), StringUtils.hasText(settings.sso().issuer()), next);
    }

    @PostMapping
    Step password(@Valid @RequestBody Credentials credentials, HttpServletRequest request) {
        Account account = signIn.checkPassword(credentials.email(), credentials.password());
        HttpSession old = request.getSession(false);
        if (old != null) {
            old.invalidate();
        }
        // Who has an authenticator gives its code first, and only then a new password.
        SignInService.Next next = account.mustChangePassword() && !account.secondFactorConfirmed()
                ? SignInService.Next.NEW_PASSWORD
                : codeStep(account);
        keep(request.getSession(true), account, next, account.mustChangePassword());
        return new Step(next);
    }

    @PostMapping("/new-password")
    Step newPassword(@Valid @RequestBody NewPassword body, HttpServletRequest request,
            HttpServletResponse response) {
        HttpSession session = request.getSession(false);
        Account account = waiting(session, SignInService.Next.NEW_PASSWORD).account();
        Account changed = signIn.changePassword(account, body.password());
        // With an authenticator, this step is reached only after its code or a recovery code.
        if (changed.secondFactorConfirmed()) {
            open(changed, request, response);
            return new Step(null);
        }
        keep(session, changed, SignInService.Next.SET_UP_CODE, false);
        return new Step(SignInService.Next.SET_UP_CODE);
    }

    @GetMapping("/code-setup")
    SignInService.Setup codeSetup(HttpSession session) {
        Account account = waiting(session, SignInService.Next.SET_UP_CODE).account();
        SignInService.Setup setup = signIn.newSecondFactor(account);
        Pending pending = (Pending) session.getAttribute(PENDING);
        session.setAttribute(PENDING, new Pending(pending.companyId(), pending.id(), pending.next(),
                pending.until(), setup.secret(), pending.proof(), pending.newPasswordDue()));
        return setup;
    }

    @PostMapping("/code")
    SignedIn code(@Valid @RequestBody Code body, HttpServletRequest request,
            HttpServletResponse response) {
        Waiting waiting = waiting(request.getSession(false),
                SignInService.Next.SET_UP_CODE, SignInService.Next.CODE);
        Pending pending = waiting.pending();
        Account account = waiting.account();
        List<String> recoveryCodes = List.of();
        if (pending.next() == SignInService.Next.CODE) {
            signIn.checkCode(account, body.code());
        } else if (pending.newSecret() != null) {
            recoveryCodes = signIn.confirmSecondFactor(account, pending.newSecret(), body.code());
        } else {
            throw SignInService.startAgain();
        }
        SignInService.Next next = passwordStepOrOpen(account, pending, request, response);
        return new SignedIn(recoveryCodes, next);
    }

    @PostMapping("/recovery")
    SignedIn recovery(@Valid @RequestBody Recovery body, HttpServletRequest request,
            HttpServletResponse response) {
        Waiting waiting = waiting(request.getSession(false), SignInService.Next.CODE);
        Account account = waiting.account();
        signIn.useRecoveryCode(account, body.code());
        // Not read from the session again: a parallel request may have changed it by now.
        return new SignedIn(List.of(), passwordStepOrOpen(account, waiting.pending(), request, response));
    }

    /** After the second factor: the step that is still due, or null once signed in. */
    private SignInService.Next passwordStepOrOpen(Account account, Pending pending,
            HttpServletRequest request, HttpServletResponse response) {
        if (pending.newPasswordDue()) {
            keep(request.getSession(false), account, SignInService.Next.NEW_PASSWORD, false);
            return SignInService.Next.NEW_PASSWORD;
        }
        open(account, request, response);
        return null;
    }

    private void open(Account account, HttpServletRequest request, HttpServletResponse response) {
        request.getSession(false).removeAttribute(PENDING);
        sessions.open(account, request, response);
        signIn.signedIn(account);
    }

    static SignInService.Next codeStep(Account account) {
        return account.secondFactorConfirmed() ? SignInService.Next.CODE : SignInService.Next.SET_UP_CODE;
    }

    static void keep(HttpSession session, Account account, SignInService.Next next,
            boolean newPasswordDue) {
        Instant until = Instant.now().plusSeconds(MINUTES_TO_FINISH * 60);
        Proof proof = new Proof(account.passwordHash(), account.signInResets(), account.secondFactorSecret());
        session.setAttribute(PENDING,
                new Pending(account.companyId(), account.id(), next, until, null, proof, newPasswordDue));
    }

    private Waiting waiting(HttpSession session, SignInService.Next... allowed) {
        Object stored = session == null ? null : session.getAttribute(PENDING);
        if (stored instanceof Pending pending
                && pending.until().isAfter(Instant.now())
                && List.of(allowed).contains(pending.next())) {
            Account account = signIn.current(pending.companyId(), pending.id())
                    .orElseThrow(SignInService::startAgain);
            Proof proof = pending.proof();
            if (account.signInResets() != proof.signInResets()
                    || !account.passwordHash().equals(proof.passwordHash())
                    || !Objects.equals(account.secondFactorSecret(), proof.secondFactorSecret())) {
                throw SignInService.startAgain();
            }
            return new Waiting(pending, account);
        }
        throw SignInService.startAgain();
    }
}
