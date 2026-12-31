package com.medicare.dao;

import com.medicare.config.DatabaseConnection;
import com.medicare.exception.DatabaseOperationException;
import com.medicare.model.Appointment;
import com.medicare.model.enums.AppointmentStatus;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Data Access Object for `appointments` with joined patient/doctor info and dashboard statistics.
 */
public class AppointmentDAO extends BaseDAO<Appointment> {

    private static final String BASE_SELECT = """
            SELECT a.*,
                   p.full_name AS patient_name, p.phone AS patient_phone,
                   d.full_name AS doctor_name, d.specialization AS doctor_specialization,
                   d.room_number, d.consultation_fee
            FROM appointments a
            INNER JOIN patients p ON a.patient_id = p.patient_id
            INNER JOIN doctors d ON a.doctor_id = d.doctor_id
            """;

    @Override
    protected Appointment mapRow(ResultSet rs) throws SQLException {
        Appointment appt = new Appointment();
        appt.setAppointmentId(rs.getInt("appointment_id"));
        appt.setBookingCode(rs.getString("booking_code"));
        appt.setPatientId(rs.getInt("patient_id"));
        appt.setDoctorId(rs.getInt("doctor_id"));
        appt.setAppointmentDate(getLocalDate(rs, "appointment_date"));
        appt.setAppointmentTime(getLocalTime(rs, "appointment_time"));
        appt.setStatus(AppointmentStatus.valueOf(rs.getString("status")));
        appt.setReason(rs.getString("reason"));
        appt.setNotes(rs.getString("notes"));
        appt.setCreatedAt(getLocalDateTime(rs, "created_at"));
        appt.setUpdatedAt(getLocalDateTime(rs, "updated_at"));
        appt.setPatientName(rs.getString("patient_name"));
        appt.setPatientPhone(rs.getString("patient_phone"));
        appt.setDoctorName(rs.getString("doctor_name"));
        appt.setDoctorSpecialization(rs.getString("doctor_specialization"));
        appt.setRoomNumber(rs.getString("room_number"));
        appt.setConsultationFee(rs.getBigDecimal("consultation_fee"));
        return appt;
    }

    @Override
    public Appointment save(Appointment appt) throws DatabaseOperationException {
        String sql = """
                INSERT INTO appointments (booking_code, patient_id, doctor_id, appointment_date, appointment_time, status, reason, notes)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, appt.getBookingCode());
            ps.setInt(2, appt.getPatientId());
            ps.setInt(3, appt.getDoctorId());
            ps.setDate(4, Date.valueOf(appt.getAppointmentDate()));
            ps.setTime(5, Time.valueOf(appt.getAppointmentTime()));
            ps.setString(6, appt.getStatus().name());
            ps.setString(7, appt.getReason());
            ps.setString(8, appt.getNotes());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    appt.setAppointmentId(keys.getInt(1));
                }
            }
            return findById(appt.getAppointmentId()).orElse(appt);
        } catch (SQLException ex) {
            throw new DatabaseOperationException("Failed to book appointment: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Optional<Appointment> findById(Integer id) throws DatabaseOperationException {
        return querySingle(BASE_SELECT + " WHERE a.appointment_id = ?", ps -> ps.setInt(1, id));
    }

    @Override
    public List<Appointment> findAll() throws DatabaseOperationException {
        return queryList(BASE_SELECT + " ORDER BY a.appointment_date DESC, a.appointment_time DESC", null);
    }

    public List<Appointment> findByPatientId(int patientId) throws DatabaseOperationException {
        return queryList(BASE_SELECT + " WHERE a.patient_id = ? ORDER BY a.appointment_date DESC, a.appointment_time DESC",
                ps -> ps.setInt(1, patientId));
    }

    public List<Appointment> findByDoctorId(int doctorId) throws DatabaseOperationException {
        return queryList(BASE_SELECT + " WHERE a.doctor_id = ? ORDER BY a.appointment_date DESC, a.appointment_time ASC",
                ps -> ps.setInt(1, doctorId));
    }

    public List<Appointment> findByDate(LocalDate date) throws DatabaseOperationException {
        return queryList(BASE_SELECT + " WHERE a.appointment_date = ? ORDER BY a.appointment_time ASC",
                ps -> ps.setDate(1, Date.valueOf(date)));
    }

    public Set<LocalTime> findBookedSlots(int doctorId, LocalDate date) throws DatabaseOperationException {
        Set<LocalTime> slots = new HashSet<>();
        String sql = """
                SELECT appointment_time FROM appointments
                WHERE doctor_id = ? AND appointment_date = ? AND status <> 'CANCELLED'
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, doctorId);
            ps.setDate(2, Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Time t = rs.getTime(1);
                    if (t != null) {
                        slots.add(t.toLocalTime());
                    }
                }
            }
            return slots;
        } catch (SQLException ex) {
            throw new DatabaseOperationException("Failed to fetch booked slots: " + ex.getMessage(), ex);
        }
    }

    public boolean isSlotBooked(int doctorId, LocalDate date, LocalTime time) throws DatabaseOperationException {
        String sql = """
                SELECT COUNT(*) FROM appointments
                WHERE doctor_id = ? AND appointment_date = ? AND appointment_time = ? AND status <> 'CANCELLED'
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, doctorId);
            ps.setDate(2, Date.valueOf(date));
            ps.setTime(3, Time.valueOf(time));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException ex) {
            throw new DatabaseOperationException("Failed to check slot availability: " + ex.getMessage(), ex);
        }
    }

    @Override
    public boolean update(Appointment appt) throws DatabaseOperationException {
        String sql = """
                UPDATE appointments
                SET appointment_date = ?, appointment_time = ?, status = ?, reason = ?, notes = ?
                WHERE appointment_id = ?
                """;
        return executeUpdate(sql, ps -> {
            ps.setDate(1, Date.valueOf(appt.getAppointmentDate()));
            ps.setTime(2, Time.valueOf(appt.getAppointmentTime()));
            ps.setString(3, appt.getStatus().name());
            ps.setString(4, appt.getReason());
            ps.setString(5, appt.getNotes());
            ps.setInt(6, appt.getAppointmentId());
        }) > 0;
    }

    public boolean updateStatus(int appointmentId, AppointmentStatus status, String notes)
            throws DatabaseOperationException {
        String sql = "UPDATE appointments SET status = ?, notes = COALESCE(?, notes) WHERE appointment_id = ?";
        return executeUpdate(sql, ps -> {
            ps.setString(1, status.name());
            ps.setString(2, notes);
            ps.setInt(3, appointmentId);
        }) > 0;
    }

    public int countTodayAppointments() throws DatabaseOperationException {
        return countSingle("SELECT COUNT(*) FROM appointments WHERE appointment_date = CURDATE() AND status <> 'CANCELLED'");
    }

    public int countByStatus(AppointmentStatus status) throws DatabaseOperationException {
        String sql = "SELECT COUNT(*) FROM appointments WHERE status = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException ex) {
            throw new DatabaseOperationException("Failed to count appointments by status: " + ex.getMessage(), ex);
        }
    }

    public Map<AppointmentStatus, Integer> getStatusStatistics() throws DatabaseOperationException {
        Map<AppointmentStatus, Integer> stats = new HashMap<>();
        for (AppointmentStatus s : AppointmentStatus.values()) {
            stats.put(s, 0);
        }
        String sql = "SELECT status, COUNT(*) AS cnt FROM appointments GROUP BY status";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                stats.put(AppointmentStatus.valueOf(rs.getString("status")), rs.getInt("cnt"));
            }
            return stats;
        } catch (SQLException ex) {
            throw new DatabaseOperationException("Failed to aggregate status statistics: " + ex.getMessage(), ex);
        }
    }

    public Map<String, Integer> getSpecializationStatistics() throws DatabaseOperationException {
        Map<String, Integer> stats = new LinkedHashMap<>();
        String sql = """
                SELECT d.specialization, COUNT(*) AS cnt
                FROM appointments a
                INNER JOIN doctors d ON a.doctor_id = d.doctor_id
                WHERE a.status <> 'CANCELLED'
                GROUP BY d.specialization
                ORDER BY cnt DESC
                """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                stats.put(rs.getString("specialization"), rs.getInt("cnt"));
            }
            return stats;
        } catch (SQLException ex) {
            throw new DatabaseOperationException("Failed to aggregate department statistics: " + ex.getMessage(), ex);
        }
    }

    public String generateNextBookingCode() throws DatabaseOperationException {
        int nextSeq = countSingle("SELECT COALESCE(MAX(appointment_id), 0) + 1 FROM appointments");
        return String.format("APT-%d-%04d", LocalDate.now().getYear(), nextSeq);
    }

    private int countSingle(String sql) throws DatabaseOperationException {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) {
            throw new DatabaseOperationException("Database count query failed: " + ex.getMessage(), ex);
        }
    }

    @Override
    public boolean deleteById(Integer id) throws DatabaseOperationException {
        return updateStatus(id, AppointmentStatus.CANCELLED, null);
    }
}
