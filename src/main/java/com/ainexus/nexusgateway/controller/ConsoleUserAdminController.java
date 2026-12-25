package com.ainexus.nexusgateway.controller;

import com.ainexus.nexusgateway.dto.ConsolePerson;
import com.ainexus.nexusgateway.service.ConsoleUserAdminService;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Lets an admin add people and choose their apps. */
@RestController
@RequestMapping("/v1/console/people")
@ResponseStatus(HttpStatus.NO_CONTENT)
public class ConsoleUserAdminController {

    public record NewPerson(String email, String role, String startPassword) {}
    public record PersonAndApp(String email, String application) {}
    public record Person(String email) {}

    private final ConsoleUserAdminService service;

    public ConsoleUserAdminController(ConsoleUserAdminService service) {
        this.service = service;
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public List<ConsolePerson> everybody(Principal admin) {
        return service.everybody(admin.getName());
    }

    @PostMapping("/add")
    public void add(Principal admin, @RequestBody NewPerson person) {
        service.addPerson(admin.getName(), person.email(), person.role(), person.startPassword());
    }

    @PostMapping("/give-app")
    public void giveApp(Principal admin, @RequestBody PersonAndApp request) {
        service.giveApp(admin.getName(), request.email(), request.application());
    }

    @PostMapping("/take-app")
    public void takeApp(Principal admin, @RequestBody PersonAndApp request) {
        service.takeApp(admin.getName(), request.email(), request.application());
    }

    @PostMapping("/switch-off")
    public void switchOff(Principal admin, @RequestBody Person person) {
        service.switchOff(admin.getName(), person.email());
    }

    @PostMapping("/switch-on")
    public void switchOn(Principal admin, @RequestBody Person person) {
        service.switchOn(admin.getName(), person.email());
    }
}
