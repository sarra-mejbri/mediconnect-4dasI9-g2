package org.example.rendezvous_mediconnect;

import org.example.rendezvous_mediconnect.config.RendezVousDatabaseHealthIndicator;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RendezVousDatabaseHealthIndicatorTests {
    @Test
    void reportsUpWhenConnectionIsValid() throws SQLException {
        AtomicBoolean closed = new AtomicBoolean();
        Connection connection = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(), new Class<?>[]{Connection.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "isValid" -> true;
                    case "close" -> { closed.set(true); yield null; }
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        DataSource dataSource = (DataSource) Proxy.newProxyInstance(
                DataSource.class.getClassLoader(), new Class<?>[]{DataSource.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("getConnection")) return connection;
                    throw new UnsupportedOperationException(method.getName());
                });

        assertEquals("UP", new RendezVousDatabaseHealthIndicator(dataSource).health().getStatus().getCode());
        assertTrue(closed.get());
    }

    @Test
    void reportsDownWhenConnectionFails() throws SQLException {
        DataSource dataSource = (DataSource) Proxy.newProxyInstance(
                DataSource.class.getClassLoader(), new Class<?>[]{DataSource.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("getConnection")) throw new SQLException("Connexion indisponible");
                    throw new UnsupportedOperationException(method.getName());
                });

        assertEquals("DOWN", new RendezVousDatabaseHealthIndicator(dataSource).health().getStatus().getCode());
    }
}
