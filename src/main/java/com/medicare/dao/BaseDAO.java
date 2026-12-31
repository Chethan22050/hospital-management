package com.medicare.dao;

import com.medicare.config.DatabaseConnection;
import com.medicare.exception.DatabaseOperationException;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Abstract JDBC base DAO encapsulating query helpers and ResultSet mapping.
 */
public abstract class BaseDAO<T> implements DAO<T, Integer> {

    protected Connection getConnection() throws DatabaseOperationException {
        return DatabaseConnection.getConnection();
    }

    protected abstract T mapRow(ResultSet rs) throws SQLException;

    protected List<T> queryList(String sql, StatementConfigurer configurer) throws DatabaseOperationException {
        List<T> results = new ArrayList<>();
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (configurer != null) {
                configurer.configure(ps);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
            }
            return results;
        } catch (SQLException ex) {
            throw new DatabaseOperationException("Database query failed: " + ex.getMessage(), ex);
        }
    }

    protected Optional<T> querySingle(String sql, StatementConfigurer configurer) throws DatabaseOperationException {
        List<T> list = queryList(sql, configurer);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    protected int executeUpdate(String sql, StatementConfigurer configurer) throws DatabaseOperationException {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (configurer != null) {
                configurer.configure(ps);
            }
            return ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DatabaseOperationException("Database update failed: " + ex.getMessage(), ex);
        }
    }

    protected static LocalDate getLocalDate(ResultSet rs, String col) throws SQLException {
        Date d = rs.getDate(col);
        return d != null ? d.toLocalDate() : null;
    }

    protected static LocalTime getLocalTime(ResultSet rs, String col) throws SQLException {
        Time t = rs.getTime(col);
        return t != null ? t.toLocalTime() : null;
    }

    protected static LocalDateTime getLocalDateTime(ResultSet rs, String col) throws SQLException {
        Timestamp ts = rs.getTimestamp(col);
        return ts != null ? ts.toLocalDateTime() : null;
    }

    @FunctionalInterface
    protected interface StatementConfigurer {
        void configure(PreparedStatement ps) throws SQLException;
    }
}
