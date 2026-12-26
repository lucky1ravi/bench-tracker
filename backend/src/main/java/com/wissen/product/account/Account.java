package com.wissen.product.account;

import com.wissen.product.history.History;
import java.time.Instant;
import java.util.UUID;

/** A user as the database holds it. It holds secrets, so it never leaves the server. */
public record Account(
        UUID id,
        UUID companyId,
        String email,
        String name,
        Role role,
        String passwordHash,
        boolean mustChangePassword,
        String secondFactorSecret,
        boolean secondFactorConfirmed,
        long secondFactorLastStep,
        int failedSignIns,
        Instant lockedUntil,
        boolean active,
        int signInResets) {

    public boolean isLocked(Instant now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    /** As the change log names who did something: the email tells equal names apart. */
    public History.Who asWho() {
        return new History.Who(id, name + " (" + email + ")");
    }

    /** As the change log names the record that was changed. */
    public History.Subject asSubject() {
        return new History.Subject("User", id, name);
    }
}
