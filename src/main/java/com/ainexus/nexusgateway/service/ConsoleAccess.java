package com.ainexus.nexusgateway.service;

import com.ainexus.nexusgateway.entity.Application;
import com.ainexus.nexusgateway.entity.ConsoleUser;
import com.ainexus.nexusgateway.exception.NexusException;
import com.ainexus.nexusgateway.repository.ApplicationRepository;
import com.ainexus.nexusgateway.repository.ConsoleUserRepository;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * What may this person do? It asks Postgres on every click, so a change works at once.
 * The session only tells us who the person is.
 */
@Service
public class ConsoleAccess {

    private final ConsoleUserRepository users;
    private final ApplicationRepository apps;

    public ConsoleAccess(ConsoleUserRepository users, ApplicationRepository apps) {
        this.users = users;
        this.apps = apps;
    }

    public ConsoleUser activePerson(String email) {
        return users.findByEmailIgnoreCase(email)
                .filter(ConsoleUser::isActive)
                .orElseThrow(() -> new NexusException(401, "NOT_LOGGED_IN", "Please log in again"));
    }

    public void onlyAdmin(String email) {
        if (!activePerson(email).isAdmin()) {
            throw new NexusException(403, "NOT_ALLOWED", "Only an admin can do this");
        }
    }

    public List<Application> appsOf(String email) {
        ConsoleUser person = activePerson(email);
        return person.isAdmin() ? apps.findAllByOrderByName() : apps.findAppsOf(person.getId());
    }

    // The same answer for "not yours" and "does not exist", so nobody can find out which apps there are
    public Application appOf(String email, String appName) {
        return appsOf(email).stream()
                .filter(app -> app.getName().equals(appName))
                .findFirst()
                .orElseThrow(() -> new NexusException(404, "APP_NOT_FOUND", "There is no such app"));
    }
}
