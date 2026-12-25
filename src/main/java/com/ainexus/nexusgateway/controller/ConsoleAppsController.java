package com.ainexus.nexusgateway.controller;

import com.ainexus.nexusgateway.dto.UsageReport;
import com.ainexus.nexusgateway.entity.Application;
import com.ainexus.nexusgateway.service.ConsoleAccess;
import com.ainexus.nexusgateway.service.UsageService;
import java.security.Principal;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Shows a person their apps, and the usage of each one. */
@RestController
@RequestMapping("/v1/console/apps")
public class ConsoleAppsController {

    private final ConsoleAccess access;
    private final UsageService usage;

    public ConsoleAppsController(ConsoleAccess access, UsageService usage) {
        this.access = access;
        this.usage = usage;
    }

    @GetMapping
    public List<String> myApps(Principal person) {
        return access.appsOf(person.getName()).stream().map(Application::getName).toList();
    }

    @GetMapping("/{appName}/usage")
    public UsageReport usage(Principal person, @PathVariable String appName) {
        return usage.reportFor(access.appOf(person.getName(), appName));
    }
}
