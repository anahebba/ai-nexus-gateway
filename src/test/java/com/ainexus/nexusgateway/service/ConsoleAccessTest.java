package com.ainexus.nexusgateway.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ainexus.nexusgateway.entity.Application;
import com.ainexus.nexusgateway.entity.ConsoleUser;
import com.ainexus.nexusgateway.repository.ApplicationRepository;
import com.ainexus.nexusgateway.repository.ConsoleUserRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests who may see what: Ananya is an admin, and Ravi is a developer of the salary app. */
class ConsoleAccessTest {

    private final ConsoleUserRepository users = mock(ConsoleUserRepository.class);
    private final ApplicationRepository apps = mock(ApplicationRepository.class);
    private final ConsoleAccess access = new ConsoleAccess(users, apps);
    private final ConsoleUser ravi = new ConsoleUser("ravi@example.com", "hash", "DEVELOPER");

    @BeforeEach
    void setUp() {
        Application salaryApp = app("salary-app");
        Application leaveApp = app("leave-app");
        when(users.findByEmailIgnoreCase("ananya@example.com"))
                .thenReturn(Optional.of(new ConsoleUser("ananya@example.com", "hash", "ADMIN")));
        when(users.findByEmailIgnoreCase("ravi@example.com")).thenReturn(Optional.of(ravi));
        when(apps.findAllByOrderByName()).thenReturn(List.of(leaveApp, salaryApp));
        when(apps.findAppsOf(ravi.getId())).thenReturn(List.of(salaryApp));
    }

    @Test
    void anAdminSeesEveryApp() {
        assertThat(access.appsOf("ananya@example.com")).hasSize(2);
    }

    @Test
    void aDeveloperSeesOnlyTheirApps() {
        assertThat(access.appOf("ravi@example.com", "salary-app").getName()).isEqualTo("salary-app");
        assertThat(access.appsOf("ravi@example.com")).hasSize(1);
    }

    @Test
    void anotherTeamsAppLooksLikeAnAppThatDoesNotExist() {
        assertThatThrownBy(() -> access.appOf("ravi@example.com", "leave-app"))
                .hasMessage("There is no such app");
        assertThatThrownBy(() -> access.appOf("ravi@example.com", "nonsense"))
                .hasMessage("There is no such app");
    }

    @Test
    void aNewDeveloperSeesNothing() {
        when(apps.findAppsOf(ravi.getId())).thenReturn(List.of());

        assertThat(access.appsOf("ravi@example.com")).isEmpty();
    }

    @Test
    void somebodyWhoIsSwitchedOffIsOutAtTheNextClick() {
        ravi.switchOff();

        assertThatThrownBy(() -> access.appsOf("ravi@example.com")).hasMessage("Please log in again");
    }

    @Test
    void aDeveloperCannotDoAnAdminsWork() {
        assertThatThrownBy(() -> access.onlyAdmin("ravi@example.com")).hasMessage("Only an admin can do this");
    }

    @Test
    void viewersAndAuditorsCanOnlyLook() {
        when(users.findByEmailIgnoreCase("meera@example.com"))
                .thenReturn(Optional.of(new ConsoleUser("meera@example.com", "hash", "VIEWER")));

        when(users.findByEmailIgnoreCase("auditor@example.com"))
                .thenReturn(Optional.of(new ConsoleUser("auditor@example.com", "hash", "AUDITOR")));

        access.notReader("ravi@example.com");
        assertThatThrownBy(() -> access.notReader("meera@example.com"))
                .hasMessage("You can look, but not change anything");
        assertThatThrownBy(() -> access.notReader("auditor@example.com"))
                .hasMessage("You can look, but not change anything");
    }

    @Test
    void anAuditorSeesEveryAppAndTheAuditPages() {
        when(users.findByEmailIgnoreCase("auditor@example.com"))
                .thenReturn(Optional.of(new ConsoleUser("auditor@example.com", "hash", "AUDITOR")));

        assertThat(access.appsOf("auditor@example.com")).hasSize(2);
        access.onlyAdminOrAuditor("auditor@example.com");
        assertThatThrownBy(() -> access.onlyAdmin("auditor@example.com")).hasMessage("Only an admin can do this");
        assertThatThrownBy(() -> access.onlyAdminOrAuditor("ravi@example.com"))
                .hasMessage("Only an admin or an auditor can see this");
    }

    private Application app(String name) {
        Application app = mock(Application.class);
        when(app.getName()).thenReturn(name);
        return app;
    }
}
