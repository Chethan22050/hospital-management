package com.medicare.dao;

import com.medicare.config.DatabaseConnection;
import com.medicare.exception.DatabaseOperationException;
import com.medicare.model.Admin;
import com.medicare.model.User;
import com.medicare.model.enums.Role;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for authentication accounts in the `users` table.
 */
public class UserDAO extends BaseDAO<User> {

    @Override
    protected User mapRow(ResultSet rs) throws SQLException {
        Role role = Role.valueOf(rs.getString("role"));
        Admin user = new Admin();
        user.setUserId(rs.getInt("user_id"));
        user.setUsername(rs.getString("username"));
        user.setEmail(rs.getString("email"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setRole(role);
        user.setActive(rs.getBoolean("is_active"));
        user.setLastLogin(getLocalDateTime(rs, "last_login"));
        user.setCreatedAt(getLocalDateTime(rs, "created_at"));
        return user;
    }

    @Override
    public User save(User entity) throws DatabaseOperationException {
        String sql = "INSERT INTO users (username, email, password_hash, role, is_active) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, entity.getUsername());
            ps.setString(2, entity.getEmail());
            ps.setString(3, entity.getPasswordHash());
            ps.setString(4, entity.getRole().name());
            ps.setBoolean(5, entity.isActive());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    entity.setUserId(keys.getInt(1));
                }
            }
            return entity;
        } catch (SQLException ex) {
            throw new DatabaseOperationException("Failed to create user account: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Optional<User> findById(Integer id) throws DatabaseOperationException {
        return querySingle("SELECT * FROM users WHERE user_id = ?", ps -> ps.setInt(1, id));
    }

    public Optional<User> findByUsernameOrEmail(String identifier) throws DatabaseOperationException {
        String sql = "SELECT * FROM users WHERE username = ? OR email = ?";
        return querySingle(sql, ps -> {
            ps.setString(1, identifier);
            ps.setString(2, identifier);
        });
    }

    public boolean existsByUsernameOrEmail(String username, String email) throws DatabaseOperationException {
        String sql = "SELECT COUNT(*) FROM users WHERE username = ? OR email = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException ex) {
            throw new DatabaseOperationException("Failed to verify account uniqueness: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<User> findAll() throws DatabaseOperationException {
        return queryList("SELECT * FROM users ORDER BY created_at DESC", null);
    }

    @Override
    public boolean update(User entity) throws DatabaseOperationException {
        String sql = "UPDATE users SET username = ?, email = ?, is_active = ? WHERE user_id = ?";
        return executeUpdate(sql, ps -> {
            ps.setString(1, entity.getUsername());
            ps.setString(2, entity.getEmail());
            ps.setBoolean(3, entity.isActive());
            ps.setInt(4, entity.getUserId());
        }) > 0;
    }

    public boolean updatePassword(int userId, String newPasswordHash) throws DatabaseOperationException {
        String sql = "UPDATE users SET password_hash = ? WHERE user_id = ?";
        return executeUpdate(sql, ps -> {
            ps.setString(1, newPasswordHash);
            ps.setInt(2, userId);
        }) > 0;
    }

    public void updateLastLogin(int userId) throws DatabaseOperationException {
        executeUpdate("UPDATE users SET last_login = NOW() WHERE user_id = ?", ps -> ps.setInt(1, userId));
    }

    public boolean setActiveStatus(int userId, boolean active) throws DatabaseOperationException {
        return executeUpdate("UPDATE users SET is_active = ? WHERE user_id = ?", ps -> {
            ps.setBoolean(1, active);
            ps.setInt(2, userId);
        }) > 0;
    }

    @Override
    public boolean deleteById(Integer id) throws DatabaseOperationException {
        return executeUpdate("DELETE FROM users WHERE user_id = ?", ps -> ps.setInt(1, id)) > 0;
    }
}
