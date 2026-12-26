package com.wissen.product.history;

import com.wissen.product.auth.SignedInUser;
import com.wissen.product.data.CompanyScope;
import com.wissen.product.web.AppException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class HistoryController {

    private final CompanyScope scope;
    private final History history;

    @GetMapping("/api/history")
    History.Page history(@AuthenticationPrincipal SignedInUser user,
            @RequestParam(defaultValue = "1") int page) {
        if (page < 1) {
            throw new AppException(HttpStatus.BAD_REQUEST, "There is no such page.");
        }
        return scope.call(user.companyId(), () -> history.page(page));
    }
}
