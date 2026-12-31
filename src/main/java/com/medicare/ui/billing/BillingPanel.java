package com.medicare.ui.billing;

import com.medicare.exception.MedicareException;
import com.medicare.model.Appointment;
import com.medicare.model.Bill;
import com.medicare.model.Payment;
import com.medicare.model.User;
import com.medicare.model.enums.BillStatus;
import com.medicare.model.enums.PaymentMethod;
import com.medicare.model.enums.Role;
import com.medicare.security.SessionContext;
import com.medicare.service.BillingService;
import com.medicare.ui.components.ModernTable;
import com.medicare.ui.components.RefreshableView;
import com.medicare.ui.components.RoundedPanel;
import com.medicare.ui.components.StatCard;
import com.medicare.ui.components.UIHelper;
import com.medicare.ui.theme.ThemePalette;
import com.medicare.ui.theme.UIFonts;
import com.medicare.util.DateTimeUtil;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

/**
 * Billing, Payment History, and Invoice Management Module.
 */
public class BillingPanel extends JPanel implements RefreshableView {

    private final BillingService billingService = new BillingService();

    private final StatCard totalBillsCard;
    private final StatCard collectedCard;
    private final StatCard balanceCard;

    private final JTextField searchField = UIHelper.styledTextField("Filter invoice no, patient, booking code...");
    private final JComboBox<String> statusBox = new JComboBox<>(new String[]{"ALL", "UNPAID", "PARTIAL", "PAID"});

    private final DefaultTableModel billModel;
    private final ModernTable billTable;
    private final DefaultTableModel paymentModel;

    private List<Bill> allBills = new ArrayList<>();
    private List<Bill> filteredBills = new ArrayList<>();

    public BillingPanel() {
        setLayout(new BorderLayout(0, 14));
        setBackground(ThemePalette.CANVAS_BG);

        // Top KPI Row
        JPanel kpiRow = new JPanel(new GridLayout(1, 3, 14, 0));
        kpiRow.setOpaque(false);
        totalBillsCard = new StatCard("Total Invoices", "0", "Generated bills", "CAL", ThemePalette.PRIMARY_BLUE_SOFT, ThemePalette.PRIMARY_BLUE);
        collectedCard = new StatCard("Total Settled", "₹0.00", "Recorded payments", "CHECK", ThemePalette.TEAL_SOFT, ThemePalette.TEAL_TEXT);
        balanceCard = new StatCard("Pending Balance", "₹0.00", "Due balance", "MONEY", ThemePalette.WARNING_BG, ThemePalette.WARNING_TEXT);
        kpiRow.add(totalBillsCard);
        kpiRow.add(collectedCard);
        kpiRow.add(balanceCard);

        // Middle & Bottom Split
        JPanel tablesGrid = new JPanel(new GridLayout(2, 1, 0, 14));
        tablesGrid.setOpaque(false);

        // Invoices Table Card
        RoundedPanel billCard = new RoundedPanel(14, ThemePalette.SURFACE_WHITE, ThemePalette.BORDER_LIGHT);
        billCard.setLayout(new BorderLayout(0, 10));
        billCard.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JPanel toolbar = new JPanel(new BorderLayout(0, 8));
        toolbar.setOpaque(false);
        JLabel title = new JLabel("Invoices & Billing Statements");
        title.setFont(UIFonts.CARD_TITLE);
        title.setForeground(ThemePalette.TEXT_PRIMARY);

        JPanel controlsBar = new JPanel(new BorderLayout(10, 0));
        controlsBar.setOpaque(false);

        JPanel leftFilters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftFilters.setOpaque(false);
        searchField.addActionListener(e -> applyFilters());
        statusBox.setFont(UIFonts.BODY);
        statusBox.addActionListener(e -> applyFilters());
        leftFilters.add(searchField);
        leftFilters.add(statusBox);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);

        User current = SessionContext.getCurrentUser();
        boolean canGenerate = current != null && (current.getRole() == Role.ADMIN || current.getRole() == Role.DOCTOR);
        boolean canRecordPayment = current != null && (current.getRole() == Role.ADMIN || current.getRole() == Role.PATIENT);
        if (canGenerate) {
            JButton genBtn = UIHelper.tealButton("+ Generate Bill");
            genBtn.addActionListener(e -> openGenerateBillDialog());
            actions.add(genBtn);
        }

        if (canRecordPayment) {
            JButton payBtn = UIHelper.primaryButton("Record Payment");
            payBtn.addActionListener(e -> openRecordPaymentDialog());
            actions.add(payBtn);
        }
        JButton invoiceBtn = UIHelper.secondaryButton("View / Print Invoice");
        invoiceBtn.addActionListener(e -> openInvoicePreview());

        actions.add(invoiceBtn);

        controlsBar.add(leftFilters, BorderLayout.WEST);
        controlsBar.add(actions, BorderLayout.EAST);

        toolbar.add(title, BorderLayout.NORTH);
        toolbar.add(controlsBar, BorderLayout.CENTER);

        String[] billCols = {"Invoice No", "Booking", "Patient", "Doctor", "Consult Fee", "Extras", "Tax", "Total", "Paid", "Due", "Status"};
        billModel = new DefaultTableModel(billCols, 0);
        billTable = new ModernTable(billModel);
        billTable.attachStatusBadgeRenderer(10);

        billCard.add(toolbar, BorderLayout.NORTH);
        billCard.add(ModernTable.wrapInScrollPane(billTable), BorderLayout.CENTER);

        // Payment History Card
        RoundedPanel payCard = new RoundedPanel(14, ThemePalette.SURFACE_WHITE, ThemePalette.BORDER_LIGHT);
        payCard.setLayout(new BorderLayout(0, 10));
        payCard.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        JLabel payTitle = new JLabel("Payment Transaction History");
        payTitle.setFont(UIFonts.CARD_TITLE);
        payTitle.setForeground(ThemePalette.TEXT_PRIMARY);

        String[] payCols = {"Transaction Ref", "Invoice No", "Patient", "Method", "Amount Paid", "Date & Time", "Remarks"};
        paymentModel = new DefaultTableModel(payCols, 0);
        ModernTable paymentTable = new ModernTable(paymentModel);

        payCard.add(payTitle, BorderLayout.NORTH);
        payCard.add(ModernTable.wrapInScrollPane(paymentTable), BorderLayout.CENTER);

        tablesGrid.add(billCard);
        tablesGrid.add(payCard);

        add(kpiRow, BorderLayout.NORTH);
        add(tablesGrid, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        new SwingWorker<BillingPayload, Void>() {
            @Override
            protected BillingPayload doInBackground() throws Exception {
                return new BillingPayload(
                        billingService.getBillsForCurrentUser(),
                        billingService.getPaymentHistoryForCurrentUser()
                );
            }

            @Override
            protected void done() {
                try {
                    BillingPayload data = get();
                    allBills = data.bills();
                    applyFilters();

                    BigDecimal totalPaid = BigDecimal.ZERO;
                    BigDecimal totalDue = BigDecimal.ZERO;
                    for (Bill b : allBills) {
                        totalPaid = totalPaid.add(b.getPaidAmount());
                        if (b.getBillStatus() != BillStatus.REFUNDED) {
                            totalDue = totalDue.add(b.getBalanceDue());
                        }
                    }
                    totalBillsCard.setValue(String.valueOf(allBills.size()));
                    collectedCard.setValue(DateTimeUtil.formatCurrency(totalPaid));
                    balanceCard.setValue(DateTimeUtil.formatCurrency(totalDue));

                    paymentModel.setRowCount(0);
                    for (Payment p : data.payments()) {
                        paymentModel.addRow(new Object[]{
                                p.getTransactionRef(),
                                p.getInvoiceNumber(),
                                p.getPatientName(),
                                p.getPaymentMethod().getDisplayName(),
                                DateTimeUtil.formatCurrency(p.getAmountPaid()),
                                DateTimeUtil.formatDateTime(p.getPaymentDate()),
                                p.getRemarks()
                        });
                    }
                } catch (Exception ex) {
                    UIHelper.showError(BillingPanel.this, "Failed to load billing records: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void applyFilters() {
        String q = searchField.getText().trim().toLowerCase();
        String status = (String) statusBox.getSelectedItem();

        filteredBills = new ArrayList<>();
        billModel.setRowCount(0);
        for (Bill b : allBills) {
            boolean okStatus = "ALL".equals(status) || b.getBillStatus().name().equals(status);
            boolean okQuery = q.isEmpty()
                    || b.getInvoiceNumber().toLowerCase().contains(q)
                    || b.getPatientName().toLowerCase().contains(q)
                    || b.getBookingCode().toLowerCase().contains(q);
            if (okStatus && okQuery) {
                filteredBills.add(b);
                billModel.addRow(new Object[]{
                        b.getInvoiceNumber(),
                        b.getBookingCode(),
                        b.getPatientName(),
                        b.getDoctorName(),
                        DateTimeUtil.formatCurrency(b.getConsultationFee()),
                        DateTimeUtil.formatCurrency(b.getExtraCharges()),
                        DateTimeUtil.formatCurrency(b.getTaxAmount()),
                        DateTimeUtil.formatCurrency(b.getTotalAmount()),
                        DateTimeUtil.formatCurrency(b.getPaidAmount()),
                        DateTimeUtil.formatCurrency(b.getBalanceDue()),
                        b.getBillStatus().name()
                });
            }
        }
    }

    private Bill getSelectedBill() {
        int row = billTable.getSelectedRow();
        if (row < 0) {
            UIHelper.showError(this, "Please select an invoice row first.");
            return null;
        }
        return filteredBills.get(billTable.convertRowIndexToModel(row));
    }

    private void openInvoicePreview() {
        Bill bill = getSelectedBill();
        if (bill == null) return;
        new SwingWorker<List<Payment>, Void>() {
            @Override
            protected List<Payment> doInBackground() throws Exception {
                return billingService.getPaymentsForBill(bill.getBillId());
            }

            @Override
            protected void done() {
                try {
                    Frame owner = (Frame) SwingUtilities.getWindowAncestor(BillingPanel.this);
                    new InvoicePreviewDialog(owner, bill, get()).setVisible(true);
                } catch (Exception ex) {
                    UIHelper.showError(BillingPanel.this, "Unable to open invoice: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void openGenerateBillDialog() {
        new SwingWorker<List<Appointment>, Void>() {
            @Override
            protected List<Appointment> doInBackground() throws Exception {
                return billingService.getUnbilledAppointments();
            }

            @Override
            protected void done() {
                try {
                    List<Appointment> unbilled = get();
                    if (unbilled.isEmpty()) {
                        UIHelper.showError(BillingPanel.this, "All active appointments already have generated bills.");
                        return;
                    }
                    showGenerateModal(unbilled);
                } catch (Exception ex) {
                    UIHelper.showError(BillingPanel.this, "Failed to load unbilled appointments: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void showGenerateModal(List<Appointment> unbilled) {
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(owner, "Generate Appointment Bill", true);
        dlg.setSize(490, 360);
        dlg.setLocationRelativeTo(owner);
        dlg.setLayout(new BorderLayout());

        String[] items = new String[unbilled.size()];
        for (int i = 0; i < unbilled.size(); i++) {
            Appointment a = unbilled.get(i);
            items[i] = a.getBookingCode() + " - " + a.getPatientName() + " (" + DateTimeUtil.formatCurrency(a.getConsultationFee()) + ")";
        }

        JComboBox<String> apptCombo = new JComboBox<>(items);
        JTextField extraFld = UIHelper.styledTextField("0.00");
        extraFld.setText("0.00");
        JTextField discFld = UIHelper.styledTextField("0.00");
        discFld.setText("0.00");
        JTextField notesFld = UIHelper.styledTextField("Lab test / Medicine / Consultation details");

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(ThemePalette.SURFACE_WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        addRow(form, gbc, 0, "Appointment *", apptCombo);
        addRow(form, gbc, 1, "Lab / Procedure Charges (INR)", extraFld);
        addRow(form, gbc, 2, "Discount (INR)", discFld);
        addRow(form, gbc, 3, "Invoice Notes", notesFld);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        footer.setBackground(ThemePalette.ROW_ALT);
        JButton cancel = UIHelper.secondaryButton("Cancel");
        cancel.addActionListener(e -> dlg.dispose());
        JButton create = UIHelper.tealButton("Generate Invoice");
        footer.add(cancel);
        footer.add(create);

        create.addActionListener(e -> {
            Appointment chosen = unbilled.get(apptCombo.getSelectedIndex());
            try {
                BigDecimal extra = new BigDecimal(extraFld.getText().trim());
                BigDecimal disc = new BigDecimal(discFld.getText().trim());
                Bill generated = billingService.generateBill(chosen.getAppointmentId(), extra, disc, notesFld.getText());
                dlg.dispose();
                UIHelper.showSuccess(BillingPanel.this,
                        "Invoice " + generated.getInvoiceNumber() + " generated ("
                                + DateTimeUtil.formatCurrency(generated.getTotalAmount()) + ").");
                refreshData();
            } catch (NumberFormatException ex) {
                UIHelper.showError(dlg, "Charges and discount must be valid numeric values.");
            } catch (MedicareException ex) {
                UIHelper.showError(dlg, ex.getMessage());
            }
        });

        dlg.add(form, BorderLayout.CENTER);
        dlg.add(footer, BorderLayout.SOUTH);
        dlg.setVisible(true);
    }

    private void openRecordPaymentDialog() {
        Bill bill = getSelectedBill();
        if (bill == null) return;
        if (bill.getBalanceDue().compareTo(BigDecimal.ZERO) <= 0) {
            UIHelper.showError(this, "Invoice " + bill.getInvoiceNumber() + " is already paid in full.");
            return;
        }

        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(owner, "Record Payment - " + bill.getInvoiceNumber(), true);
        dlg.setSize(440, 310);
        dlg.setLocationRelativeTo(owner);
        dlg.setLayout(new BorderLayout());

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(ThemePalette.SURFACE_WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField amountFld = UIHelper.styledTextField("Amount");
        amountFld.setText(bill.getBalanceDue().toPlainString());
        JComboBox<PaymentMethod> methodBox = UIHelper.styledComboBox(PaymentMethod.values());
        JTextField remarksFld = UIHelper.styledTextField("e.g. Paid at counter / UPI Ref");

        addRow(form, gbc, 0, "Balance Due", new JLabel(DateTimeUtil.formatCurrency(bill.getBalanceDue())));
        addRow(form, gbc, 1, "Amount to Pay (INR) *", amountFld);
        addRow(form, gbc, 2, "Payment Method *", methodBox);
        addRow(form, gbc, 3, "Remarks", remarksFld);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        footer.setBackground(ThemePalette.ROW_ALT);
        JButton cancel = UIHelper.secondaryButton("Cancel");
        cancel.addActionListener(e -> dlg.dispose());
        JButton pay = UIHelper.primaryButton("Confirm Payment");
        footer.add(cancel);
        footer.add(pay);

        pay.addActionListener(e -> {
            try {
                BigDecimal amount = new BigDecimal(amountFld.getText().trim());
                PaymentMethod method = (PaymentMethod) methodBox.getSelectedItem();
                Payment payment = billingService.recordPayment(bill.getBillId(), amount, method, remarksFld.getText());
                dlg.dispose();
                UIHelper.showSuccess(BillingPanel.this,
                        "Payment recorded! Ref: " + payment.getTransactionRef());
                refreshData();
            } catch (NumberFormatException ex) {
                UIHelper.showError(dlg, "Enter a valid numeric payment amount.");
            } catch (MedicareException ex) {
                UIHelper.showError(dlg, ex.getMessage());
            }
        });

        dlg.add(form, BorderLayout.CENTER);
        dlg.add(footer, BorderLayout.SOUTH);
        dlg.setVisible(true);
    }

    private void addRow(JPanel p, GridBagConstraints gbc, int row, String label, java.awt.Component comp) {
        gbc.gridy = row;
        gbc.gridx = 0;
        gbc.weightx = 0.4;
        p.add(UIHelper.fieldLabel(label), gbc);
        gbc.gridx = 1;
        gbc.weightx = 0.6;
        p.add(comp, gbc);
    }

    private record BillingPayload(List<Bill> bills, List<Payment> payments) {
    }
}
