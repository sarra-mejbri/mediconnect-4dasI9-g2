package org.example.rendezvous_mediconnect.config;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

@Component("rendezVousDatabase")
public class RendezVousDatabaseHealthIndicator implements HealthIndicator {
    private static final String DATABASE_NAME = "rendezvous_db";
    private final DataSource dataSource;

    public RendezVousDatabaseHealthIndicator(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Health health() {
        try (Connection connection = dataSource.getConnection()) {
            if (connection.isValid(2)) {
                return Health.up()
                        .withDetail("database", DATABASE_NAME)
                        .build();
            }
        } catch (SQLException ignored) {
            // Ne pas exposer les détails de connexion dans la réponse publique de santé.
        }

        return Health.down()
                .withDetail("database", DATABASE_NAME)
                .withDetail("message", "Connexion MySQL indisponible")
                .build();
    }
}
