package com.medicare.dao;

import com.medicare.config.DatabaseConnection;
import com.medicare.exception.DatabaseOperationException;
import com.medicare.model.Doctor;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for `doctors` joined with `users`.
 * Demonstrates Method Overloading across findDoctors(...) query variants.
 */
public class DoctorDAO extends BaseDAO<Doctor> {

    private static final String BASE_SELECT = """
            SELECT d.*, u.username, u.email, u.password_hash, u.is_active, u.last_login, u.created_at AS user_created_at
            FROM doctors d
            INNER JOIN users u ON d.user_id = u.user_id
            """;

    @Override
    protected Doctor mapRow(ResultSet rs) throws SQLException {
        return new Doctor(
                rs.getInt("user_id"),
                rs.getString("username"),
                rs.getString("email"),
                rs.getString("password_hash"),
                rs.getBoolean("is_active"),
                getLocalDateTime(rs, "last_login"),
                getLocalDateTime(rs, "user_created_at"),
                rs.getInt("doctor_id"),
                rs.getString("full_name"),
                rs.getString("specialization"),
                rs.getString("qualification"),
                rs.getInt("experience_years"),
                rs.getString("phone"),
                rs.getBigDecimal("consultation_fee"),
                rs.getString("room_number"),
                rs.getBoolean("is_available")
        );
    }

    @Override
    public Doctor save(Doctor doctor) throws DatabaseOperationException {
        String insertUserSql = "INSERT INTO users (username, email, password_hash, role, is_active) VALUES (?, ?, ?, 'DOCTOR', ?)";
        String insertDoctorSql = """
                INSERT INTO doctors (user_id, full_name, specialization, qualification, experience_years, phone, consultation_fee, room_number, is_available)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            try (PreparedStatement psUser = conn.prepareStatement(insertUserSql, Statement.RETURN_GENERATED_KEYS)) {
                psUser.setString(1, doctor.getUsername());
                psUser.setString(2, doctor.getEmail());
                psUser.setString(3, doctor.getPasswordHash());
                psUser.setBoolean(4, doctor.isActive());
                psUser.executeUpdate();
                try (ResultSet keys = psUser.getGeneratedKeys()) {
                    if (keys.next()) {
                        doctor.setUserId(keys.getInt(1));
                    }
                }
            }

            try (PreparedStatement psDoc = conn.prepareStatement(insertDoctorSql, Statement.RETURN_GENERATED_KEYS)) {
                psDoc.setInt(1, doctor.getUserId());
                psDoc.setString(2, doctor.getFullName());
                psDoc.setString(3, doctor.getSpecialization());
                psDoc.setString(4, doctor.getQualification());
                psDoc.setInt(5, doctor.getExperienceYears());
                psDoc.setString(6, doctor.getPhone());
                psDoc.setBigDecimal(7, doctor.getConsultationFee());
                psDoc.setString(8, doctor.getRoomNumber());
                psDoc.setBoolean(9, doctor.isAvailable());
                psDoc.executeUpdate();
                try (ResultSet keys = psDoc.getGeneratedKeys()) {
                    if (keys.next()) {
                        doctor.setDoctorId(keys.getInt(1));
                    }
                }
            }

            conn.commit();
            return doctor;
        } catch (SQLException ex) {
            DatabaseConnection.rollbackQuietly(conn);
            throw new DatabaseOperationException("Failed to create doctor profile: " + ex.getMessage(), ex);
        } finally {
            DatabaseConnection.restoreAutoCommitQuietly(conn);
            if (conn != null) {
                try {
                    conn.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }

    @Override
    public Optional<Doctor> findById(Integer doctorId) throws DatabaseOperationException {
        return querySingle(BASE_SELECT + " WHERE d.doctor_id = ?", ps -> ps.setInt(1, doctorId));
    }

    public Optional<Doctor> findByUserId(int userId) throws DatabaseOperationException {
        return querySingle(BASE_SELECT + " WHERE d.user_id = ?", ps -> ps.setInt(1, userId));
    }

    @Override
    public List<Doctor> findAll() throws DatabaseOperationException {
        return queryList(BASE_SELECT + " ORDER BY d.full_name ASC", null);
    }

    // Method Overloading: 1) Active available doctors
    public List<Doctor> findDoctors() throws DatabaseOperationException {
        return queryList(BASE_SELECT + " WHERE u.is_active = TRUE AND d.is_available = TRUE ORDER BY d.full_name ASC", null);
    }

    // Method Overloading: 2) Filter by specialization
    public List<Doctor> findDoctors(String specialization) throws DatabaseOperationException {
        if (specialization == null || specialization.isBlank() || "All".equalsIgnoreCase(specialization)) {
            return findDoctors();
        }
        String sql = BASE_SELECT + """
                WHERE u.is_active = TRUE AND d.is_available = TRUE AND d.specialization = ?
                ORDER BY d.full_name ASC
                """;
        return queryList(sql, ps -> ps.setString(1, specialization));
    }

    // Method Overloading: 3) Filter by specialization and working date
    public List<Doctor> findDoctors(String specialization, LocalDate date) throws DatabaseOperationException {
        DayOfWeek day = date.getDayOfWeek();
        String sql = BASE_SELECT + """
                INNER JOIN doctor_availability da ON da.doctor_id = d.doctor_id
                WHERE u.is_active = TRUE AND d.is_available = TRUE
                  AND da.is_active = TRUE AND da.day_of_week = ?
                  AND (? = 'All' OR d.specialization = ?)
                ORDER BY d.full_name ASC
                """;
        String spec = (specialization == null || specialization.isBlank()) ? "All" : specialization;
        return queryList(sql, ps -> {
            ps.setString(1, day.name());
            ps.setString(2, spec);
            ps.setString(3, spec);
        });
    }

    public List<Doctor> search(String keyword) throws DatabaseOperationException {
        String pattern = "%" + (keyword == null ? "" : keyword.trim()) + "%";
        String sql = BASE_SELECT + """
                WHERE d.full_name LIKE ? OR d.specialization LIKE ? OR d.phone LIKE ? OR u.email LIKE ?
                ORDER BY d.full_name ASC
                """;
        return queryList(sql, ps -> {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
            ps.setString(4, pattern);
        });
    }

    public List<String> findAllSpecializations() throws DatabaseOperationException {
        List<String> specs = new ArrayList<>();
        String sql = "SELECT DISTINCT specialization FROM doctors ORDER BY specialization ASC";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                specs.add(rs.getString(1));
            }
            return specs;
        } catch (SQLException ex) {
            throw new DatabaseOperationException("Failed to fetch specializations: " + ex.getMessage(), ex);
        }
    }

    @Override
    public boolean update(Doctor doctor) throws DatabaseOperationException {
        String sql = """
                UPDATE doctors d
                INNER JOIN users u ON d.user_id = u.user_id
                SET d.full_name = ?, d.specialization = ?, d.qualification = ?, d.experience_years = ?,
                    d.phone = ?, d.consultation_fee = ?, d.room_number = ?, d.is_available = ?,
                    u.email = ?, u.is_active = ?
                WHERE d.doctor_id = ?
                """;
        return executeUpdate(sql, ps -> {
            ps.setString(1, doctor.getFullName());
            ps.setString(2, doctor.getSpecialization());
            ps.setString(3, doctor.getQualification());
            ps.setInt(4, doctor.getExperienceYears());
            ps.setString(5, doctor.getPhone());
            ps.setBigDecimal(6, doctor.getConsultationFee());
            ps.setString(7, doctor.getRoomNumber());
            ps.setBoolean(8, doctor.isAvailable());
            ps.setString(9, doctor.getEmail());
            ps.setBoolean(10, doctor.isActive());
            ps.setInt(11, doctor.getDoctorId());
        }) > 0;
    }

    public int countTotalDoctors() throws DatabaseOperationException {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM doctors d INNER JOIN users u ON d.user_id = u.user_id WHERE u.is_active = TRUE");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) {
            throw new DatabaseOperationException("Failed to count doctors: " + ex.getMessage(), ex);
        }
    }

    @Override
    public boolean deleteById(Integer doctorId) throws DatabaseOperationException {
        Optional<Doctor> doc = findById(doctorId);
        if (doc.isEmpty()) {
            return false;
        }
        return executeUpdate("UPDATE users SET is_active = FALSE WHERE user_id = ?",
                ps -> ps.setInt(1, doc.get().getUserId())) > 0;
    }
}
