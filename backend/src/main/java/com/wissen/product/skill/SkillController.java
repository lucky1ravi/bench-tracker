package com.wissen.product.skill;

import com.wissen.product.auth.SignedInUser;
import com.wissen.product.skill.SkillRepository.Skill;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** See SecurityConfig for who may call. The company always comes from who is signed in. */
@RestController
@RequestMapping("/api/skills")
@RequiredArgsConstructor
public class SkillController {

    record NewSkill(String name) {
    }

    record Rename(String name, String oldName) {
    }

    private final SkillService skills;

    @PatchMapping("/{id}")
    Skill rename(@AuthenticationPrincipal SignedInUser user, @PathVariable UUID id,
            @RequestBody Rename rename) {
        return skills.rename(user.companyId(), user.id(), id, rename.oldName(), rename.name());
    }

    @GetMapping
    List<Skill> all(@AuthenticationPrincipal SignedInUser user) {
        return skills.all(user.companyId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Skill add(@AuthenticationPrincipal SignedInUser user, @RequestBody NewSkill skill) {
        return skills.add(user.companyId(), user.id(), skill.name());
    }
}
