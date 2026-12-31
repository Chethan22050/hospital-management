package com.medicare.dao;

import com.medicare.config.DatabaseConnection;
import com.medicare.exception.DatabaseOperationException;
import com.medicare.model.DoctorAvailability;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for managing weekly doctor availability schedules.
 */
public class DoctorAvailabilityDAO extends BaseDAO<DoctorAvailability> {

    @Override
    protected DoctorAvailability mapRow(ResultSet rs) throws SQLException {
        DoctorAvailability avail = new DoctorAvailability();
        avail.setAvailabilityId(rs.getInt("availability_id"));
        avail.setDoctorId(rs.getInt("doctor_id"));
        avail.setDayOfWeek(DayOfWeek.valueOf(rs.getString("day_of_week")));
        avail.setStartTime(getLocalTime(rs, "start_time"));
        avail.setEndTime(getLocalTime(rs, "end_time"));
        avail.setSlotDurationMins(rs.getInt("slot_duration_mins"));
        avail.setActive(rs.getBoolean("is_active"));
        return avail;
    }

    @Override
    public DoctorAvailability save(DoctorAvailability avail) throws DatabaseOperationException {
        String sql = """
                INSERT INTO doctor_availability (doctor_id, day_of_week, start_time, end_time, slot_duration_mins, is_active)
                VALUES (?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    start_time = VALUES(start_time),
                    end_time = VALUES(end_time),
                    slot_duration_mins = VALUES(slot_duration_mins),
                    is_active = VALUES(is_active)
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, avail.getDoctorId());
            ps.setString(2, avail.getDayOfWeek().name());
            ps.setTime(3, Time.valueOf(avail.getStartTime()));
            ps.setTime(4, Time.valueOf(avail.getEndTime()));
            ps.setInt(5, avail.getSlotDurationMins());
            ps.setBoolean(6, avail.isActive());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    avail.setAvailabilityId(keys.getInt(1));
                }
            }
            return avail;
        } catch (SQLException ex) {
            throw new DatabaseOperationException("Failed to save doctor availability: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Optional<DoctorAvailability> findById(Integer id) throws DatabaseOperationException {
        return querySingle("SELECT * FROM doctor_availability WHERE availability_id = ?", ps -> ps.setInt(1, id));
    }

    public List<DoctorAvailability> findByDoctorId(int doctorId) throws DatabaseOperationException {
        String sql = """
                SELECT * FROM doctor_availability
                WHERE doctor_id = ?
                ORDER BY FIELD(day_of_week, 'MONDAY','TUESDAY','WEDNESDAY','THURSDAY','FRIDAY','SATURDAY','SUNDAY')
                """;
        return queryList(sql, ps -> ps.setInt(1, doctorId));
    }

    public Optional<DoctorAvailability> findByDoctorAndDay(int doctorId, DayOfWeek day) throws DatabaseOperationException {
        String sql = "SELECT * FROM doctor_availability WHERE doctor_id = ? AND day_of_week = ? AND is_active = TRUE";
        return querySingle(sql, ps -> {
            ps.setInt(1, doctorId);
            ps.setString(2, day.name());
        });
    }

    @Override
    public List<DoctorAvailability> findAll() throws DatabaseOperationException {
        return queryList("SELECT * FROM doctor_availability", null);
    }

    @Override
    public boolean update(DoctorAvailability entity) throws DatabaseOperationException {
        save(entity);
        return true;
    }

    @Override
    public boolean deleteById(Integer id) throws DatabaseOperationException {
        return executeUpdate("DELETE FROM doctor_availability WHERE availability_id = ?", ps -> ps.setInt(1, id)) > 0;
    }
}
