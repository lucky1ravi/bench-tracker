package com.wissen.product.account;

import com.wissen.product.auth.SignedInUser;
import com.wissen.product.web.CsvDownload;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** For admins only (see SecurityConfig). The company always comes from who is signed in. */
@RestController
@RequestMapping("/api/team")
@RequiredArgsConstructor
public class TeamController {

    record Member(UUID id, String email, String name, Role role, boolean active,
            boolean authenticatorSetUp) {
    }

    // The page shows these as they are, so they say what to correct and never repeat what was typed.
    private static final String NO_NAME = "Enter a name.";
    private static final String NO_EMAIL = "Enter a work email address, such as name@example.com.";
    private static final String NO_PASSWORD = "The temporary password needs at least 12 characters.";

    record NewMember(
            @NotBlank(message = NO_EMAIL) @Email(message = NO_EMAIL)
            @Size(max = 254, message = NO_EMAIL) String email,
            @NotBlank(message = NO_NAME)
            @Size(max = 100, message = "Use a name of at most 100 characters.") String name,
            @NotNull(message = "Choose a role.") Role role,
            @NotNull(message = NO_PASSWORD) String temporaryPassword) {

        // Spaces around a name or an address are not part of it, so they go before the checks.
        NewMember {
            email = email == null ? null : email.strip().toLowerCase(Locale.ROOT);
            name = name == null ? null : name.strip();
        }

        @Override
        public String toString() {
            return "NewMember[role=" + role + "]";
        }
    }

    /** Only the fields to change; the others are null. The rules are those for adding. */
    record Changes(
            @Size(min = 1, message = NO_EMAIL) @Email(message = NO_EMAIL)
            @Size(max = 254, message = NO_EMAIL) String email,
            @Size(min = 1, message = NO_NAME)
            @Size(max = 100, message = "Use a name of at most 100 characters.") String name,
            Role role) {

        Changes {
            email = email == null ? null : email.strip().toLowerCase(Locale.ROOT);
            name = name == null ? null : name.strip();
        }

        @Override
        public String toString() {
            return "Changes[role=" + role + "]";
        }
    }

    record Added(UUID id) {
    }

    record Temporary(@NotNull(message = NO_PASSWORD) String temporaryPassword) {

        @Override
        public String toString() {
            return "Temporary[]";
        }
    }

    private final TeamService team;

    /** Says the first thing to correct, in the order of the form. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail wrongInput(MethodArgumentNotValidException refused) {
        String first = Stream.of("name", "email", "role", "temporaryPassword")
                .map(refused.getBindingResult()::getFieldError)
                .filter(Objects::nonNull)
                .map(FieldError::getDefaultMessage)
                .findFirst()
                .orElseThrow();
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, first);
    }

    @GetMapping
    List<Member> members(@AuthenticationPrincipal SignedInUser user) {
        return team.members(user.companyId()).stream()
                .map(a -> new Member(a.id(), a.email(), a.name(), a.role(), a.active(),
                        a.secondFactorConfirmed()))
                .toList();
    }

    /** The list as a file, in the same order. */
    @GetMapping("/csv")
    ResponseEntity<byte[]> csv(@AuthenticationPrincipal SignedInUser user) {
        List<List<String>> rows = team.members(user.companyId()).stream()
                .map(a -> List.of(a.name(), a.email(), a.role().label(),
                        a.active() ? "Active" : "Deactivated"))
                .toList();
        return CsvDownload.of("users.csv", List.of("Name", "Work email", "Role", "Status"), rows);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Added add(@AuthenticationPrincipal SignedInUser user, @Valid @RequestBody NewMember member) {
        return new Added(team.add(user.companyId(), user.id(), member.email(), member.name(),
                member.role(), member.temporaryPassword()));
    }

    @PatchMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void edit(@AuthenticationPrincipal SignedInUser user, @PathVariable UUID id,
            @Valid @RequestBody Changes changes) {
        team.edit(user.companyId(), user.id(), id, changes.email(), changes.name(), changes.role());
    }

    @PostMapping("/{id}/temporary-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void setTemporaryPassword(@AuthenticationPrincipal SignedInUser user, @PathVariable UUID id,
            @Valid @RequestBody Temporary temporary) {
        team.setTemporaryPassword(user.companyId(), user.id(), id, temporary.temporaryPassword());
    }

    @PostMapping("/{id}/reset-authenticator")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void resetAuthenticator(@AuthenticationPrincipal SignedInUser user, @PathVariable UUID id) {
        team.resetAuthenticator(user.companyId(), user.id(), id);
    }

    @PostMapping("/{id}/deactivate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deactivate(@AuthenticationPrincipal SignedInUser user, @PathVariable UUID id) {
        team.deactivate(user.companyId(), user.id(), id);
    }

    @PostMapping("/{id}/reactivate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void reactivate(@AuthenticationPrincipal SignedInUser user, @PathVariable UUID id) {
        team.reactivate(user.companyId(), user.id(), id);
    }
}
