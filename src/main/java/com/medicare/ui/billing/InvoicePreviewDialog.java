package com.medicare.ui.billing;

import com.medicare.exception.MedicareException;
import com.medicare.model.Bill;
import com.medicare.model.Payment;
import com.medicare.ui.components.UIHelper;
import com.medicare.ui.theme.ThemePalette;
import com.medicare.util.InvoiceExporter;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.io.File;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Invoice preview modal supporting physical/PDF printing via PrinterJob
 * and downloading formatted .TXT or .HTML invoices via File Handling.
 */
public class InvoicePreviewDialog extends JDialog {

    private final InvoiceExporter exporter;

    public InvoicePreviewDialog(Frame owner, Bill bill, List<Payment> payments) {
        super(owner, "Invoice Preview - " + bill.getInvoiceNumber(), true);
        this.exporter = new InvoiceExporter(bill, payments);
        setSize(700, 650);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        getContentPane().setBackground(ThemePalette.CANVAS_BG);

        JTextArea previewArea = new JTextArea(exporter.formatExportContent());
        previewArea.setEditable(false);
        previewArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        previewArea.setBackground(ThemePalette.SURFACE_WHITE);
        previewArea.setForeground(ThemePalette.TEXT_PRIMARY);
        previewArea.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JScrollPane scroll = new JScrollPane(previewArea);
        scroll.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        footer.setBackground(ThemePalette.SURFACE_WHITE);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, ThemePalette.BORDER_LIGHT));

        JButton exportTxtBtn = UIHelper.secondaryButton("Download .TXT");
        exportTxtBtn.addActionListener(e -> exportInvoice(".txt", "Text Invoice (*.txt)", "txt"));

        JButton exportHtmlBtn = UIHelper.tealButton("Download .HTML");
        exportHtmlBtn.addActionListener(e -> exportInvoice(".html", "HTML Printable Invoice (*.html)", "html"));

        JButton printBtn = UIHelper.primaryButton("Print Invoice");
        printBtn.addActionListener(e -> {
            try {
                exporter.printWithDialog();
            } catch (MedicareException ex) {
                UIHelper.showError(this, ex.getMessage());
            }
        });

        JButton closeBtn = UIHelper.secondaryButton("Close");
        closeBtn.addActionListener(e -> dispose());

        footer.add(exportTxtBtn);
        footer.add(exportHtmlBtn);
        footer.add(printBtn);
        footer.add(closeBtn);

        add(scroll, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
    }

    private void exportInvoice(String defaultExt, String desc, String ext) {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("invoice" + defaultExt));
        chooser.setFileFilter(new FileNameExtensionFilter(desc, ext));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File target = chooser.getSelectedFile();
            if (!target.getName().toLowerCase().endsWith(defaultExt)) {
                target = new File(target.getAbsolutePath() + defaultExt);
            }
            try {
                File saved = exporter.exportToFile(target);
                UIHelper.showSuccess(this, "Invoice saved to:\n" + saved.getAbsolutePath());
            } catch (MedicareException ex) {
                UIHelper.showError(this, ex.getMessage());
            }
        }
    }
}
