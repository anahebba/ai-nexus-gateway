package com.ainexus.nexusgateway.repository;

import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** The list that says which person may see which app. */
@Repository
public class ConsoleUserAppRepository {

    private final JdbcClient database;

    public ConsoleUserAppRepository(JdbcClient database) {
        this.database = database;
    }

    /** Returns false when the person had this app already. */
    public boolean give(UUID userId, UUID applicationId) {
        return database.sql("""
                INSERT INTO console_user_app (console_user_id, application_id)
                VALUES (:userId, :applicationId)
                ON CONFLICT DO NOTHING
                """)
                .param("userId", userId).param("applicationId", applicationId).update() == 1;
    }

    /** Returns false when the person did not have this app. */
    public boolean take(UUID userId, UUID applicationId) {
        return database.sql("""
                DELETE FROM console_user_app
                WHERE console_user_id = :userId AND application_id = :applicationId
                """)
                .param("userId", userId).param("applicationId", applicationId).update() == 1;
    }
}
