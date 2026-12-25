package com.ainexus.nexusgateway.repository;

import com.ainexus.nexusgateway.dto.SecurityReport.LoginEvent;
import com.ainexus.nexusgateway.dto.SecurityReport.StoppedCalls;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Saves logins and failed tries, and reads what the security page shows. */
@Repository
public class LoginEventRepository {

    private final JdbcClient database;

    public LoginEventRepository(JdbcClient database) {
        this.database = database;
    }

    public void save(String email, String address, String result) {
        database.sql("INSERT INTO login_event (email, address, result) VALUES (:email, :address, :result)")
                .param("email", email).param("address", address).param("result", result).update();
    }

    /** One row for each lock is enough. Otherwise a stranger could fill the table. */
    public void saveLockOnce(String email, String address, OffsetDateTime since) {
        database.sql("""
                INSERT INTO login_event (email, address, result)
                SELECT :email, :address, 'LOCKED'
                WHERE NOT EXISTS (SELECT 1 FROM login_event
                                  WHERE address = :address AND result = 'LOCKED' AND happened_at >= :since)
                """)
                .param("email", email).param("address", address).param("since", since).update();
    }

    public void deleteBefore(OffsetDateTime oldest) {
        database.sql("DELETE FROM login_event WHERE happened_at < :oldest").param("oldest", oldest).update();
    }

    public List<LoginEvent> findLatest(int howMany) {
        return database.sql("""
                SELECT happened_at, email, address, result FROM login_event
                ORDER BY happened_at DESC LIMIT :howMany
                """)
                .param("howMany", howMany)
                .query((row, number) -> new LoginEvent(
                        row.getObject("happened_at", OffsetDateTime.class).toInstant(),
                        row.getString("email"), row.getString("address"), row.getString("result")))
                .list();
    }

    /** Calls that Nexus refused: too fast, no budget, or a mistake in the request. */
    public List<StoppedCalls> findStoppedCalls(OffsetDateTime since) {
        return database.sql("""
                SELECT a.name, regexp_replace(l.error_message, '[0-9]+', 'some', 'g') AS reason,
                       count(*) AS calls, max(l.created_at) AS last_at
                FROM execution_log l JOIN application a ON a.id = l.application_id
                WHERE l.status = 'REJECTED' AND l.created_at >= :since
                GROUP BY 1, 2 ORDER BY calls DESC, last_at DESC LIMIT 20
                """)
                .param("since", since)
                .query((row, number) -> new StoppedCalls(row.getString("name"), row.getString("reason"),
                        row.getLong("calls"), row.getObject("last_at", OffsetDateTime.class).toInstant()))
                .list();
    }
}
