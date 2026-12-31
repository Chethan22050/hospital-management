package com.medicare.dao;

import com.medicare.config.DatabaseConnection;
import com.medicare.exception.DatabaseOperationException;
import com.medicare.model.Payment;
import com.medicare.model.enums.BillStatus;
import com.medicare.model.enums.PaymentMethod;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for `payments`, supporting transactional settlement updates.
 */
public class PaymentDAO extends BaseDAO<Payment> {

    private static final String BASE_SELECT = """
            SELECT pay.*, b.invoice_number, p.full_name AS patient_name
            FROM payments pay
            INNER JOIN bills b ON pay.bill_id = b.bill_id
            INNER JOIN patients p ON b.patient_id = p.patient_id
            """;

    @Override
    protected Payment mapRow(ResultSet rs) throws SQLException {
        Payment payment = new Payment();
        payment.setPaymentId(rs.getInt("payment_id"));
        payment.setBillId(rs.getInt("bill_id"));
        payment.setAmountPaid(rs.getBigDecimal("amount_paid"));
        payment.setPaymentMethod(PaymentMethod.valueOf(rs.getString("payment_method")));
        payment.setTransactionRef(rs.getString("transaction_ref"));
        payment.setPaymentDate(getLocalDateTime(rs, "payment_date"));
        payment.setRemarks(rs.getString("remarks"));
        payment.setInvoiceNumber(rs.getString("invoice_number"));
        payment.setPatientName(rs.getString("patient_name"));
        return payment;
    }

    @Override
    public Payment save(Payment payment) throws DatabaseOperationException {
        return saveWithBillStatusUpdate(payment, null);
    }

    /**
     * Inserts a payment and updates the parent bill's status atomically inside a single transaction.
     */
    public Payment saveWithBillStatusUpdate(Payment payment, BillStatus newBillStatus)
            throws DatabaseOperationException {
        String insertSql = """
                INSERT INTO payments (bill_id, amount_paid, payment_method, transaction_ref, payment_date, remarks)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        String updateBillSql = "UPDATE bills SET bill_status = ? WHERE bill_id = ?";
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            try (PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, payment.getBillId());
                ps.setBigDecimal(2, payment.getAmountPaid());
                ps.setString(3, payment.getPaymentMethod().name());
                ps.setString(4, payment.getTransactionRef());
                ps.setTimestamp(5, Timestamp.valueOf(payment.getPaymentDate()));
                ps.setString(6, payment.getRemarks());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        payment.setPaymentId(keys.getInt(1));
                    }
                }
            }

            if (newBillStatus != null) {
                try (PreparedStatement psBill = conn.prepareStatement(updateBillSql)) {
                    psBill.setString(1, newBillStatus.name());
                    psBill.setInt(2, payment.getBillId());
                    psBill.executeUpdate();
                }
            }

            conn.commit();
            return findById(payment.getPaymentId()).orElse(payment);
        } catch (SQLException ex) {
            DatabaseConnection.rollbackQuietly(conn);
            throw new DatabaseOperationException("Failed to record payment: " + ex.getMessage(), ex);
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
    public Optional<Payment> findById(Integer id) throws DatabaseOperationException {
        return querySingle(BASE_SELECT + " WHERE pay.payment_id = ?", ps -> ps.setInt(1, id));
    }

    public List<Payment> findByBillId(int billId) throws DatabaseOperationException {
        return queryList(BASE_SELECT + " WHERE pay.bill_id = ? ORDER BY pay.payment_date DESC",
                ps -> ps.setInt(1, billId));
    }

    public List<Payment> findByPatientId(int patientId) throws DatabaseOperationException {
        return queryList(BASE_SELECT + " WHERE b.patient_id = ? ORDER BY pay.payment_date DESC",
                ps -> ps.setInt(1, patientId));
    }

    @Override
    public List<Payment> findAll() throws DatabaseOperationException {
        return queryList(BASE_SELECT + " ORDER BY pay.payment_date DESC", null);
    }

    public BigDecimal getTotalPaidForBill(int billId) throws DatabaseOperationException {
        String sql = "SELECT COALESCE(SUM(amount_paid), 0.00) FROM payments WHERE bill_id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, billId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        } catch (SQLException ex) {
            throw new DatabaseOperationException("Failed to compute paid amount: " + ex.getMessage(), ex);
        }
    }

    @Override
    public boolean update(Payment entity) throws DatabaseOperationException {
        String sql = "UPDATE payments SET remarks = ? WHERE payment_id = ?";
        return executeUpdate(sql, ps -> {
            ps.setString(1, entity.getRemarks());
            ps.setInt(2, entity.getPaymentId());
        }) > 0;
    }

    @Override
    public boolean deleteById(Integer id) throws DatabaseOperationException {
        return executeUpdate("DELETE FROM payments WHERE payment_id = ?", ps -> ps.setInt(1, id)) > 0;
    }
}
