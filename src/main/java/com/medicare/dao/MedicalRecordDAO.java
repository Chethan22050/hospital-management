package com.medicare.dao;

import com.medicare.config.DatabaseConnection;
import com.medicare.exception.DatabaseOperationException;
import com.medicare.model.MedicalRecord;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for `medical_records`.
 */
public class MedicalRecordDAO extends BaseDAO<MedicalRecord> {

    private static final String BASE_SELECT = """
            SELECT mr.*,
                   a.booking_code, a.appointment_date,
                   p.full_name AS patient_name,
                   d.full_name AS doctor_name
            FROM medical_records mr
            INNER JOIN appointments a ON mr.appointment_id = a.appointment_id
            INNER JOIN patients p ON mr.patient_id = p.patient_id
            INNER JOIN doctors d ON mr.doctor_id = d.doctor_id
            """;

    @Override
    protected MedicalRecord mapRow(ResultSet rs) throws SQLException {
        MedicalRecord record = new MedicalRecord();
        record.setRecordId(rs.getInt("record_id"));
        record.setAppointmentId(rs.getInt("appointment_id"));
        record.setPatientId(rs.getInt("patient_id"));
        record.setDoctorId(rs.getInt("doctor_id"));
        record.setDiagnosis(rs.getString("diagnosis"));
        record.setSymptoms(rs.getString("symptoms"));
        record.setPrescription(rs.getString("prescription"));
        record.setFollowUpDate(getLocalDate(rs, "follow_up_date"));
        record.setCreatedAt(getLocalDateTime(rs, "created_at"));
        record.setBookingCode(rs.getString("booking_code"));
        record.setAppointmentDate(getLocalDate(rs, "appointment_date"));
        record.setPatientName(rs.getString("patient_name"));
        record.setDoctorName(rs.getString("doctor_name"));
        return record;
    }

    @Override
    public MedicalRecord save(MedicalRecord record) throws DatabaseOperationException {
        String sql = """
                INSERT INTO medical_records (appointment_id, patient_id, doctor_id, diagnosis, symptoms, prescription, follow_up_date)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    diagnosis = VALUES(diagnosis),
                    symptoms = VALUES(symptoms),
                    prescription = VALUES(prescription),
                    follow_up_date = VALUES(follow_up_date)
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, record.getAppointmentId());
            ps.setInt(2, record.getPatientId());
            ps.setInt(3, record.getDoctorId());
            ps.setString(4, record.getDiagnosis());
            ps.setString(5, record.getSymptoms());
            ps.setString(6, record.getPrescription());
            if (record.getFollowUpDate() != null) {
                ps.setDate(7, Date.valueOf(record.getFollowUpDate()));
            } else {
                ps.setNull(7, Types.DATE);
            }
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    record.setRecordId(keys.getInt(1));
                }
            }
            return findByAppointmentId(record.getAppointmentId()).orElse(record);
        } catch (SQLException ex) {
            throw new DatabaseOperationException("Failed to save medical record: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Optional<MedicalRecord> findById(Integer id) throws DatabaseOperationException {
        return querySingle(BASE_SELECT + " WHERE mr.record_id = ?", ps -> ps.setInt(1, id));
    }

    public Optional<MedicalRecord> findByAppointmentId(int appointmentId) throws DatabaseOperationException {
        return querySingle(BASE_SELECT + " WHERE mr.appointment_id = ?", ps -> ps.setInt(1, appointmentId));
    }

    public List<MedicalRecord> findByPatientId(int patientId) throws DatabaseOperationException {
        return queryList(BASE_SELECT + " WHERE mr.patient_id = ? ORDER BY a.appointment_date DESC",
                ps -> ps.setInt(1, patientId));
    }

    public List<MedicalRecord> findByDoctorId(int doctorId) throws DatabaseOperationException {
        return queryList(BASE_SELECT + " WHERE mr.doctor_id = ? ORDER BY a.appointment_date DESC",
                ps -> ps.setInt(1, doctorId));
    }

    @Override
    public List<MedicalRecord> findAll() throws DatabaseOperationException {
        return queryList(BASE_SELECT + " ORDER BY mr.created_at DESC", null);
    }

    @Override
    public boolean update(MedicalRecord entity) throws DatabaseOperationException {
        save(entity);
        return true;
    }

    @Override
    public boolean deleteById(Integer id) throws DatabaseOperationException {
        return executeUpdate("DELETE FROM medical_records WHERE record_id = ?", ps -> ps.setInt(1, id)) > 0;
    }
}
