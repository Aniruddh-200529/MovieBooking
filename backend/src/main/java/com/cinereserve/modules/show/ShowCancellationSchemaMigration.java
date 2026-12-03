package com.cinereserve.modules.show;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.annotation.DependsOn;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Hibernate adds cancellation columns to existing show tables as part of the
 * configured schema update. MySQL initializes a new enum column to its first
 * enum value for existing rows, so identify legacy rows by the absence of all
 * cancellation metadata before application components read the enum.
 */
@Component
@DependsOn("entityManagerFactory")
public class ShowCancellationSchemaMigration implements InitializingBean {
    private final JdbcTemplate jdbc;

    public ShowCancellationSchemaMigration(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void afterPropertiesSet() {
        jdbc.update("""
                UPDATE movie_shows
                SET cancellation_status = CASE WHEN active THEN ? ELSE ? END,
                    cancellation_reason = CASE WHEN active THEN NULL ELSE ? END,
                    cancellation_started_at = CASE WHEN active THEN NULL ELSE CURRENT_TIMESTAMP(6) END
                WHERE cancellation_reason IS NULL
                  AND cancellation_started_at IS NULL
                  AND cancelled_at IS NULL
                  AND (cancellation_status IS NULL OR cancellation_status = '' OR cancellation_status = ?)
                """, ShowCancellationStatus.SCHEDULED.name(), ShowCancellationStatus.IN_PROGRESS.name(),
                "Legacy inactive show; cancellation processing required",
                ShowCancellationStatus.CANCELLED.name());
    }
}
