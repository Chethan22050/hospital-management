package com.medicare.dao;

import com.medicare.config.DatabaseConnection;
import com.medicare.exception.DatabaseOperationException;
import com.medicare.model.Patient;
import com.medicare.model.enums.BloodGroup;
import com.medicare.model.enums.Gender;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for `patients` joined with `users`.
 * Demonstrates JDBC Transactions for atomic patient registration.
 */
public class PatientDAO extends BaseDAO<Patient> {

    private static final String BASE_SELECT = """
            SELECT p.*, u.username, u.email, u.password_hash, u.is_active, u.last_login, u.created_at AS user_created_at
            FROM patients p
            INNER JOIN users u ON p.user_id = u.user_id
            """;

    @Override
    protected Patient mapRow(ResultSet rs) throws SQLException {
        return new Patient(
                rs.getInt("user_id"),
                rs.getString("username"),
                rs.getString("email"),
                rs.getString("password_hash"),
                rs.getBoolean("is_active"),
                getLocalDateTime(rs, "last_login"),
                getLocalDateTime(rs, "user_created_at"),
                rs.getInt("patient_id"),
                rs.getString("full_name"),
                getLocalDate(rs, "date_of_birth"),
                Gender.fromDbValue(rs.getString("gender")),
                BloodGroup.fromLabel(rs.getString("blood_group")),
                rs.getString("phone"),
                rs.getString("address"),
                rs.getString("emergency_contact")
        );
    }

    /**
     * Atomically inserts into `users` and `patients` inside a single JDBC transaction.
     */
    @Override
    public Patient save(Patient patient) throws DatabaseOperationException {
        String insertUserSql = "INSERT INTO users (username, email, password_hash, role, is_active) VALUES (?, ?, ?, 'PATIENT', ?)";
        String insertPatientSql = """
                INSERT INTO patients (user_id, full_name, date_of_birth, gender, blood_group, phone, address, emergency_contact)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            try (PreparedStatement psUser = conn.prepareStatement(insertUserSql, Statement.RETURN_GENERATED_KEYS)) {
                psUser.setString(1, patient.getUsername());
                psUser.setString(2, patient.getEmail());
                psUser.setString(3, patient.getPasswordHash());
                psUser.setBoolean(4, patient.isActive());
                psUser.executeUpdate();
                try (ResultSet keys = psUser.getGeneratedKeys()) {
                    if (keys.next()) {
                        patient.setUserId(keys.getInt(1));
                    }
                }
            }

            try (PreparedStatement psPatient = conn.prepareStatement(insertPatientSql, Statement.RETURN_GENERATED_KEYS)) {
                psPatient.setInt(1, patient.getUserId());
                psPatient.setString(2, patient.getFullName());
                psPatient.setDate(3, Date.valueOf(patient.getDateOfBirth()));
                psPatient.setString(4, patient.getGender().getDbValue());
                psPatient.setString(5, patient.getBloodGroup().getLabel());
                psPatient.setString(6, patient.getPhone());
                psPatient.setString(7, patient.getAddress());
                psPatient.setString(8, patient.getEmergencyContact());
                psPatient.executeUpdate();
                try (ResultSet keys = psPatient.getGeneratedKeys()) {
                    if (keys.next()) {
                        patient.setPatientId(keys.getInt(1));
                    }
                }
            }

            conn.commit();
            return patient;
        } catch (SQLException ex) {
            DatabaseConnection.rollbackQuietly(conn);
            throw new DatabaseOperationException("Failed to register patient: " + ex.getMessage(), ex);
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
    public Optional<Patient> findById(Integer patientId) throws DatabaseOperationException {
        return querySingle(BASE_SELECT + " WHERE p.patient_id = ?", ps -> ps.setInt(1, patientId));
    }

    public Optional<Patient> findByUserId(int userId) throws DatabaseOperationException {
        return querySingle(BASE_SELECT + " WHERE p.user_id = ?", ps -> ps.setInt(1, userId));
    }

    @Override
    public List<Patient> findAll() throws DatabaseOperationException {
        return queryList(BASE_SELECT + " ORDER BY p.full_name ASC", null);
    }

    public List<Patient> search(String keyword) throws DatabaseOperationException {
        String pattern = "%" + (keyword == null ? "" : keyword.trim()) + "%";
        String sql = BASE_SELECT + """
                WHERE p.full_name LIKE ? OR p.phone LIKE ? OR u.email LIKE ? OR u.username LIKE ?
                ORDER BY p.full_name ASC
                """;
        return queryList(sql, ps -> {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
            ps.setString(4, pattern);
        });
    }

    @Override
    public boolean update(Patient patient) throws DatabaseOperationException {
        String sql = """
                UPDATE patients p
                INNER JOIN users u ON p.user_id = u.user_id
                SET p.full_name = ?, p.date_of_birth = ?, p.gender = ?, p.blood_group = ?,
                    p.phone = ?, p.address = ?, p.emergency_contact = ?,
                    u.email = ?, u.is_active = ?
                WHERE p.patient_id = ?
                """;
        return executeUpdate(sql, ps -> {
            ps.setString(1, patient.getFullName());
            ps.setDate(2, Date.valueOf(patient.getDateOfBirth()));
            ps.setString(3, patient.getGender().getDbValue());
            ps.setString(4, patient.getBloodGroup().getLabel());
            ps.setString(5, patient.getPhone());
            ps.setString(6, patient.getAddress());
            ps.setString(7, patient.getEmergencyContact());
            ps.setString(8, patient.getEmail());
            ps.setBoolean(9, patient.isActive());
            ps.setInt(10, patient.getPatientId());
        }) > 0;
    }

    public int countTotalPatients() throws DatabaseOperationException {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM patients");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) {
            throw new DatabaseOperationException("Failed to count patients: " + ex.getMessage(), ex);
        }
    }

    @Override
    public boolean deleteById(Integer patientId) throws DatabaseOperationException {
        Optional<Patient> patient = findById(patientId);
        if (patient.isEmpty()) {
            return false;
        }
        return executeUpdate("UPDATE users SET is_active = FALSE WHERE user_id = ?",
                ps -> ps.setInt(1, patient.get().getUserId())) > 0;
    }
}
