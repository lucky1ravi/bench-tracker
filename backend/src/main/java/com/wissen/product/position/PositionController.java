package com.wissen.product.position;

import com.wissen.product.auth.SignedInUser;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** See SecurityConfig for who may call. The company always comes from who is signed in. */
@RestController
@RequestMapping("/api/positions")
@RequiredArgsConstructor
public class PositionController {

    record Today(LocalDate date) {
    }

    private final PositionService positions;

    @GetMapping
    PositionService.Page list(@AuthenticationPrincipal SignedInUser user,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "") String status,
            @RequestParam(defaultValue = "") String skill,
            @RequestParam(defaultValue = "") String location) {
        return positions.page(user.companyId(), PositionFilter.of(status, skill, location), page);
    }

    @GetMapping("/locations")
    List<String> locations(@AuthenticationPrincipal SignedInUser user) {
        return positions.locations(user.companyId());
    }

    @GetMapping("/today")
    Today today() {
        return new Today(positions.today());
    }

    @GetMapping("/{id}")
    Position one(@AuthenticationPrincipal SignedInUser user, @PathVariable UUID id) {
        return positions.byId(user.companyId(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Position add(@AuthenticationPrincipal SignedInUser user, @RequestBody PositionRules.Sent sent) {
        return positions.add(user.companyId(), user.id(), sent);
    }

    @PutMapping("/{id}")
    Position edit(@AuthenticationPrincipal SignedInUser user, @PathVariable UUID id,
            @RequestBody PositionRules.Sent sent) {
        return positions.edit(user.companyId(), user.id(), id, sent);
    }
}
