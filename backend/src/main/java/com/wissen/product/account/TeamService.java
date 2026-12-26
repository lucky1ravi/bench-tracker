package com.wissen.product.account;

import com.wissen.product.auth.PasswordWork;
import com.wissen.product.data.CompanyScope;
import com.wissen.product.history.History;
import com.wissen.product.web.AppException;
import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** The users of one company, as its admins look after them. */
@Service
@RequiredArgsConstructor
public class TeamService {

    private final CompanyScope scope;
    private final AccountRepository accounts;
    private final RecoveryCodeRepository recoveryCodes;
    private final History history;
    private final PasswordWork passwords;

    /** By name, as people read it: an accent or a small letter doesn't move a name to the end. */
    public List<Account> members(UUID company) {
        Collator words = Collator.getInstance(Locale.ROOT);
        return scope.call(company, accounts::all).stream()
                .sorted(Comparator.comparing(Account::name, words).thenComparing(Account::email))
                .toList();
    }

    public UUID add(UUID company, UUID actor, String email, String name, Role role, String temporary) {
        if (role == Role.MEMBER) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Choose a role.");
        }
        // The change log uses this name for what the app does by itself.
        if (name.equalsIgnoreCase("System")) {
            throw new AppException(HttpStatus.BAD_REQUEST, "The name \"System\" is kept for the app.");
        }
        PasswordRules.check(temporary);
        UUID id = UUID.randomUUID();
        String hash = passwords.encode(temporary);
        try {
            scope.run(company, () -> {
                accounts.add(id, company, email, name, role, hash);
                history.add(company, who(actor), new History.Subject("User", id, name), "User",
                        null, "Added as " + role.label());
            });
        } catch (DuplicateKeyException duplicate) {
            throw new AppException(HttpStatus.CONFLICT, "EMAIL_IN_USE",
                    "This work email is already in use.");
        }
        return id;
    }

    /** For a forgotten password or a lost phone without recovery codes. */
    public void resetSignIn(UUID company, UUID actor, UUID user, String temporary) {
        if (actor.equals(user)) {
            throw new AppException(HttpStatus.BAD_REQUEST,
                    "Another admin has to reset your own sign-in.");
        }
        PasswordRules.check(temporary);
        String hash = passwords.encode(temporary);
        scope.run(company, () -> {
            Account account = locked(user);
            accounts.resetSignIn(user, hash);
            recoveryCodes.removeAll(user);
            History.Who admin = who(actor);
            history.add(company, admin, account.asSubject(), "Password", null, "Password changed");
            if (account.secondFactorConfirmed()) {
                history.add(company, admin, account.asSubject(), "Sign-in reset",
                        "Authenticator set up", "Reset");
            }
        });
    }

    public void deactivate(UUID company, UUID actor, UUID user) {
        if (actor.equals(user)) {
            throw new AppException(HttpStatus.BAD_REQUEST, "You can't switch off your own account.");
        }
        scope.run(company, () -> {
            Account account = locked(user);
            accounts.deactivate(user);
            history.add(company, who(actor), account.asSubject(), "Status",
                    account.active() ? "Active" : "Deactivated", "Deactivated");
        });
    }

    /** The user with their row held, so that the old values in the log are the true ones. */
    private Account locked(UUID user) {
        return accounts.lockById(user).orElseThrow(
                () -> new AppException(HttpStatus.NOT_FOUND, "There is no such user."));
    }

    private History.Who who(UUID actor) {
        return accounts.byId(actor).orElseThrow().asWho();
    }
}
