package org.ikigaidigital.adapter.out.persistence;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

enum DatabaseKind {
    H2,
    POSTGRESQL,
    OTHER;

    static DatabaseKind of(DataSource dataSource) {
        try (Connection connection = dataSource.getConnection()) {
            String url = connection.getMetaData().getURL();
            if (url.startsWith("jdbc:h2:")) {
                return H2;
            }
            return url.startsWith("jdbc:postgresql:") ? POSTGRESQL : OTHER;
        } catch (SQLException exception) {
            throw new IllegalStateException("Cannot determine the database type", exception);
        }
    }
}
