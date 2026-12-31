package com.medicare.dao;

import com.medicare.config.DatabaseConnection;
import com.medicare.exception.DatabaseOperationException;
import com.medicare.model.Bill;
import com.medicare.model.enums.BillStatus;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for `bills` joined with appointments, patients, doctors, and payment totals.
 */
public class BillDAO extends BaseDAO<Bill> {

    private static final String BASE_SELECT = """
            SELECT b.*,
                   a.booking_code, a.appointment_date,
                   p.full_name AS patient_name, p.phone AS patient_phone,
                   d.full_name AS doctor_name,
                   COALESCE((SELECT SUM(pay.amount_paid) FROM payments pay WHERE pay.bill_id = b.bill_id), 0.00) AS paid_amount
            FROM bills b
            INNER JOIN appointments a ON b.appointment_id = a.appointment_id
            INNER JOIN patients p ON b.patient_id = p.patient_id
            INNER JOIN doctors d ON a.doctor_id = d.doctor_id
            """;

    @Override
    protected Bill mapRow(ResultSet rs) throws SQLException {
        Bill bill = new Bill();
        bill.setBillId(rs.getInt("bill_id"));
        bill.setInvoiceNumber(rs.getString("invoice_number"));
        bill.setAppointmentId(rs.getInt("appointment_id"));
        bill.setPatientId(rs.getInt("patient_id"));
        bill.setConsultationFee(rs.getBigDecimal("consultation_fee"));
        bill.setExtraCharges(rs.getBigDecimal("extra_charges"));
        bill.setDiscountAmount(rs.getBigDecimal("discount_amount"));
        bill.setTaxAmount(rs.getBigDecimal("tax_amount"));
        bill.setTotalAmount(rs.getBigDecimal("total_amount"));
        bill.setBillStatus(BillStatus.valueOf(rs.getString("bill_status")));
        bill.setNotes(rs.getString("notes"));
        bill.setGeneratedAt(getLocalDateTime(rs, "generated_at"));
        bill.setBookingCode(rs.getString("booking_code"));
        bill.setAppointmentDate(getLocalDate(rs, "appointment_date"));
        bill.setPatientName(rs.getString("patient_name"));
        bill.setPatientPhone(rs.getString("patient_phone"));
        bill.setDoctorName(rs.getString("doctor_name"));
        bill.setPaidAmount(rs.getBigDecimal("paid_amount"));
        return bill;
    }

    @Override
    public Bill save(Bill bill) throws DatabaseOperationException {
        String sql = """
                INSERT INTO bills (invoice_number, appointment_id, patient_id, consultation_fee, extra_charges,
                                   discount_amount, tax_amount, total_amount, bill_status, notes)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, bill.getInvoiceNumber());
            ps.setInt(2, bill.getAppointmentId());
            ps.setInt(3, bill.getPatientId());
            ps.setBigDecimal(4, bill.getConsultationFee());
            ps.setBigDecimal(5, bill.getExtraCharges());
            ps.setBigDecimal(6, bill.getDiscountAmount());
            ps.setBigDecimal(7, bill.getTaxAmount());
            ps.setBigDecimal(8, bill.getTotalAmount());
            ps.setString(9, bill.getBillStatus().name());
            ps.setString(10, bill.getNotes());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    bill.setBillId(keys.getInt(1));
                }
            }
            return findById(bill.getBillId()).orElse(bill);
        } catch (SQLException ex) {
            throw new DatabaseOperationException("Failed to generate bill: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Optional<Bill> findById(Integer id) throws DatabaseOperationException {
        return querySingle(BASE_SELECT + " WHERE b.bill_id = ?", ps -> ps.setInt(1, id));
    }

    public Optional<Bill> findByAppointmentId(int appointmentId) throws DatabaseOperationException {
        return querySingle(BASE_SELECT + " WHERE b.appointment_id = ?", ps -> ps.setInt(1, appointmentId));
    }

    public List<Bill> findByPatientId(int patientId) throws DatabaseOperationException {
        return queryList(BASE_SELECT + " WHERE b.patient_id = ? ORDER BY b.generated_at DESC",
                ps -> ps.setInt(1, patientId));
    }

    @Override
    public List<Bill> findAll() throws DatabaseOperationException {
        return queryList(BASE_SELECT + " ORDER BY b.generated_at DESC", null);
    }

    @Override
    public boolean update(Bill bill) throws DatabaseOperationException {
        String sql = """
                UPDATE bills
                SET consultation_fee = ?, extra_charges = ?, discount_amount = ?,
                    tax_amount = ?, total_amount = ?, bill_status = ?, notes = ?
                WHERE bill_id = ?
                """;
        return executeUpdate(sql, ps -> {
            ps.setBigDecimal(1, bill.getConsultationFee());
            ps.setBigDecimal(2, bill.getExtraCharges());
            ps.setBigDecimal(3, bill.getDiscountAmount());
            ps.setBigDecimal(4, bill.getTaxAmount());
            ps.setBigDecimal(5, bill.getTotalAmount());
            ps.setString(6, bill.getBillStatus().name());
            ps.setString(7, bill.getNotes());
            ps.setInt(8, bill.getBillId());
        }) > 0;
    }

    public boolean updateStatus(int billId, BillStatus status) throws DatabaseOperationException {
        return executeUpdate("UPDATE bills SET bill_status = ? WHERE bill_id = ?", ps -> {
            ps.setString(1, status.name());
            ps.setInt(2, billId);
        }) > 0;
    }

    public BigDecimal getTotalCollectedRevenue() throws DatabaseOperationException {
        String sql = "SELECT COALESCE(SUM(amount_paid), 0.00) FROM payments";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
        } catch (SQLException ex) {
            throw new DatabaseOperationException("Failed to calculate total revenue: " + ex.getMessage(), ex);
        }
    }

    public String generateNextInvoiceNumber() throws DatabaseOperationException {
        String sql = "SELECT COALESCE(MAX(bill_id), 0) + 1 FROM bills";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            int seq = rs.next() ? rs.getInt(1) : 1;
            return String.format("INV-%d-%04d", LocalDate.now().getYear(), seq);
        } catch (SQLException ex) {
            throw new DatabaseOperationException("Failed to generate invoice number: " + ex.getMessage(), ex);
        }
    }

    @Override
    public boolean deleteById(Integer id) throws DatabaseOperationException {
        return executeUpdate("DELETE FROM bills WHERE bill_id = ?", ps -> ps.setInt(1, id)) > 0;
    }
}
