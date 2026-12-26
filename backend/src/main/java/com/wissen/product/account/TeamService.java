package com.wissen.product.account;

import com.wissen.product.auth.PasswordWork;
import com.wissen.product.data.CompanyScope;
import com.wissen.product.history.History;
import com.wissen.product.web.AppException;
import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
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
        checkRole(role);
        checkName(name);
        PasswordRules.check(temporary);
        UUID id = UUID.randomUUID();
        String hash = passwords.encode(temporary);
        try {
            scope.run(company, () -> {
                lockAdmins(actor);
                accounts.add(id, company, email, name, role, hash);
                history.add(company, who(actor), new History.Subject("User", id, name), "User",
                        null, "Added as " + role.label());
            });
        } catch (DuplicateKeyException duplicate) {
            throw emailInUse();
        }
        return id;
    }

    /**
     * Changes the fields that are given; null leaves one as it is. A new role or email
     * ends the person's sign-ins, a new name doesn't.
     */
    public void edit(UUID company, UUID actor, UUID user, String email, String name, Role role) {
        if (role != null) {
            checkRole(role);
        }
        if (name != null) {
            checkName(name);
        }
        try {
            scope.run(company, () -> {
                List<Account> admins = lockAdmins(actor);
                Account before = locked(user);
                String newEmail = Objects.requireNonNullElse(email, before.email());
                String newName = Objects.requireNonNullElse(name, before.name());
                Role newRole = Objects.requireNonNullElse(role, before.role());
                if (newRole != Role.ADMIN) {
                    keepAnAdmin(admins, user);
                }
                accounts.edit(user, newEmail, newName, newRole,
                        newRole != before.role() || !newEmail.equals(before.email()));
                History.Who admin = who(actor);
                History.Subject subject = new History.Subject("User", user, newName);
                history.add(company, admin, subject, "Name", before.name(), newName);
                history.add(company, admin, subject, "Work email", before.email(), newEmail);
                history.add(company, admin, subject, "Role", before.role().label(), newRole.label());
            });
        } catch (DuplicateKeyException duplicate) {
            throw emailInUse();
        }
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
            lockAdmins(actor);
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
        scope.run(company, () -> {
            List<Account> admins = lockAdmins(actor);
            Account account = locked(user);
            keepAnAdmin(admins, user);
            // Also with other admins left, nobody takes their own access away.
            if (actor.equals(user)) {
                throw new AppException(HttpStatus.BAD_REQUEST,
                        "You can't switch off your own account.");
            }
            accounts.deactivate(user);
            history.add(company, who(actor), account.asSubject(), "Status",
                    account.active() ? "Active" : "Deactivated", "Deactivated");
        });
    }

    /** The role, password and authenticator are still there. An active user stays as they are. */
    public void reactivate(UUID company, UUID actor, UUID user) {
        scope.run(company, () -> {
            lockAdmins(actor);
            Account account = locked(user);
            accounts.reactivate(user);
            history.add(company, who(actor), account.asSubject(), "Status",
                    account.active() ? "Active" : "Deactivated", "Active");
        });
    }

    private static void checkRole(Role role) {
        if (role == Role.MEMBER) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Choose a role.");
        }
    }

    // The change log uses this name for what the app does by itself.
    private static void checkName(String name) {
        if (name.equalsIgnoreCase("System")) {
            throw new AppException(HttpStatus.BAD_REQUEST, "The name \"System\" is kept for the app.");
        }
    }

    private static AppException emailInUse() {
        return new AppException(HttpStatus.CONFLICT, "EMAIL_IN_USE",
                "This work email is already in use.");
    }

    /** Every change to users starts here: the one who makes it must still be an active admin. */
    private List<Account> lockAdmins(UUID actor) {
        List<Account> admins = accounts.lockActiveAdmins();
        if (admins.stream().noneMatch(admin -> admin.id().equals(actor))) {
            throw lastAdmin();
        }
        return admins;
    }

    /** Refuses to take the admin role or the access from the only active admin. */
    private static void keepAnAdmin(List<Account> admins, UUID leaving) {
        if (admins.stream().allMatch(admin -> admin.id().equals(leaving))) {
            throw lastAdmin();
        }
    }

    private static AppException lastAdmin() {
        return new AppException(HttpStatus.CONFLICT, "LAST_ADMIN",
                "The app needs at least one active admin, so this change was not made.");
    }

    /** The user with their row held,so that the old values in the log are the true ones. */
    private Account locked(UUID user) {
        return accounts.lockById(user).orElseThrow(
                () -> new AppException(HttpStatus.NOT_FOUND, "There is no such user."));
    }

    private History.Who who(UUID actor) {
        return accounts.byId(actor).orElseThrow().asWho();
    }
}
