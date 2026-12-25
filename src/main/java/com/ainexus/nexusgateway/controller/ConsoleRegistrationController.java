package com.ainexus.nexusgateway.controller;

import com.ainexus.nexusgateway.dto.AppSummary;
import com.ainexus.nexusgateway.dto.ModelChoice;
import com.ainexus.nexusgateway.dto.NewAiJob;
import com.ainexus.nexusgateway.service.AppRegistrationService;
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

/** Registers apps and adds what they need. */
@RestController
@RequestMapping("/v1/console")
public class ConsoleRegistrationController {

    public record NewApp(String name, BigDecimal budgetUsd) {}
    public record NewKey(String key) {}
    public record NewPrompt(String useCase, String systemPrompt, String userPrompt) {}
    public record Backup(String useCase, String backupProvider, String backupModel) {}

    private final AppRegistrationService service;

    public ConsoleRegistrationController(AppRegistrationService service) {
        this.service = service;
    }

    @GetMapping("/all-apps")
    public List<AppSummary> allApps(Principal person) {
        return service.allApps(person.getName());
    }

    @GetMapping("/models")
    public List<ModelChoice> models(Principal person) {
        return service.models(person.getName());
    }

    @PostMapping("/apps")
    @ResponseStatus(HttpStatus.CREATED)
    public NewKey register(Principal person, @RequestBody NewApp app) {
        return new NewKey(service.register(person.getName(), app.name(), app.budgetUsd()));
    }

    @PostMapping("/apps/{appName}/replace-key")
    public NewKey replaceKey(Principal person, @PathVariable String appName) {
        return new NewKey(service.replaceKey(person.getName(), appName));
    }

    @PostMapping("/apps/{appName}/ai-jobs")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addAiJob(Principal person, @PathVariable String appName, @RequestBody NewAiJob job) {
        service.addAiJob(person.getName(), appName, job);
    }

    @PostMapping("/apps/{appName}/prompts")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addPrompt(Principal person, @PathVariable String appName, @RequestBody NewPrompt prompt) {
        service.addPrompt(person.getName(), appName, prompt.useCase(), prompt.systemPrompt(), prompt.userPrompt());
    }

    @PostMapping("/apps/{appName}/change-backup")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changeBackup(Principal person, @PathVariable String appName, @RequestBody Backup backup) {
        service.changeBackup(person.getName(), appName, backup.useCase(), backup.backupProvider(), backup.backupModel());
    }
}
