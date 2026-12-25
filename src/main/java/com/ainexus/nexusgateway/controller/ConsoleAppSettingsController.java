package com.ainexus.nexusgateway.controller;

import com.ainexus.nexusgateway.dto.PromptSetup;
import com.ainexus.nexusgateway.service.ConsoleAppSettingsService;
import java.math.BigDecimal;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Shows and changes the prompts and the budget of one app. */
@RestController
@RequestMapping("/v1/console/apps/{appName}")
public class ConsoleAppSettingsController {

    public record PromptChoice(String useCase, int version) {}
    public record BudgetChange(BigDecimal oldBudgetUsd, BigDecimal newBudgetUsd) {}

    private final ConsoleAppSettingsService service;

    public ConsoleAppSettingsController(ConsoleAppSettingsService service) {
        this.service = service;
    }

    @GetMapping("/prompts")
    public List<PromptSetup> prompts(Principal person, @PathVariable String appName) {
        return service.promptsOf(person.getName(), appName);
    }

    @PostMapping("/switch-prompt")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void switchPrompt(Principal person, @PathVariable String appName, @RequestBody PromptChoice choice) {
        service.switchPrompt(person.getName(), appName, choice.useCase(), choice.version());
    }

    @PostMapping("/change-budget")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changeBudget(Principal person, @PathVariable String appName, @RequestBody BudgetChange change) {
        service.changeBudget(person.getName(), appName, change.oldBudgetUsd(), change.newBudgetUsd());
    }
}
