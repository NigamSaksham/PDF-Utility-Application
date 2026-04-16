package com.saksham.pdftool.ui;

import com.saksham.pdftool.controller.PDFController;
import com.saksham.pdftool.util.UIHelper;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;

/**
 * Panel for splitting a PDF into multiple output files by page ranges.
 *
 * <p>After loading a PDF, the panel displays the total page count so the user
 * knows what range values are valid. An example hint shows the expected format,
 * e.g. {@code 1-10, 11-20, 21-end}.
 */
public class SplitPanel extends JPanel {

    private final PDFController controller;

    private File selectedFile;
    private int totalPages = -1;

    private final JLabel fileLabel;
    private final JLabel pageCountLabel;
    private final JTextField rangeField;
    private final JButton loadBtn;
    private final JButton splitBtn;

    public SplitPanel(PDFController controller) {
        this.controller = controller;
        setLayout(new GridBagLayout());
        setBorder(new EmptyBorder(24, 32, 24, 32));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets  = new Insets(8, 8, 8, 8);
        gbc.anchor  = GridBagConstraints.WEST;
        gbc.fill    = GridBagConstraints.HORIZONTAL;

        // ----- Row 0: title -----
        JLabel title = new JLabel("Split PDF");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 3; gbc.weightx = 1.0;
        add(title, gbc);

        // ----- Row 1: input PDF -----
        gbc.gridwidth = 1; gbc.weightx = 0;
        gbc.gridx = 0; gbc.gridy = 1;
        add(new JLabel("Input PDF:"), gbc);

        fileLabel = UIHelper.createFileLabel("No file selected");
        gbc.gridx = 1; gbc.weightx = 1.0;
        add(fileLabel, gbc);

        loadBtn = new JButton("Browse\u2026");
        gbc.gridx = 2; gbc.weightx = 0;
        add(loadBtn, gbc);

        // ----- Row 2: page count info -----
        pageCountLabel = new JLabel(" ");
        pageCountLabel.setFont(pageCountLabel.getFont().deriveFont(Font.ITALIC, 12f));
        pageCountLabel.setForeground(UIManager.getColor("Label.disabledForeground"));
        gbc.gridx = 1; gbc.gridy = 2; gbc.gridwidth = 2;
        add(pageCountLabel, gbc);

        // ----- Row 3: page ranges -----
        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = 3;
        add(new JLabel("Page ranges:"), gbc);

        rangeField = new JTextField(20);
        rangeField.setToolTipText("e.g. 1-10, 11-20, 21-end");
        rangeField.setEnabled(false);
        gbc.gridx = 1; gbc.weightx = 1.0;
        add(rangeField, gbc);

        JLabel rangeHint = new JLabel("e.g. 1-10, 11-20, 21-end");
        rangeHint.setFont(rangeHint.getFont().deriveFont(Font.ITALIC, 11f));
        rangeHint.setForeground(UIManager.getColor("Label.disabledForeground"));
        gbc.gridx = 2; gbc.weightx = 0;
        add(rangeHint, gbc);

        // ----- Row 4: output directory hint -----
        JLabel outHint = new JLabel("Output directory chosen on save");
        outHint.setFont(outHint.getFont().deriveFont(Font.ITALIC, 12f));
        outHint.setForeground(UIManager.getColor("Label.disabledForeground"));
        gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 3;
        add(outHint, gbc);

        // ----- Row 5: split button -----
        splitBtn = new JButton("Split PDF");
        splitBtn.setEnabled(false);
        gbc.gridx = 1; gbc.gridy = 5; gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.EAST;
        add(splitBtn, gbc);

        // ----- Filler -----
        GridBagConstraints filler = new GridBagConstraints();
        filler.gridx = 0; filler.gridy = 6;
        filler.weighty = 1.0;
        filler.fill = GridBagConstraints.VERTICAL;
        add(Box.createVerticalGlue(), filler);

        // ----- Listeners -----
        loadBtn.addActionListener(e -> browseInputFile());
        splitBtn.addActionListener(e -> splitPdf());
    }

    // ------------------------------------------------------------------ load

    private void browseInputFile() {
        File f = UIHelper.chooseInputFile(this);
        if (f == null) return;
        selectedFile = f;
        UIHelper.updateFileLabel(fileLabel, f);
        pageCountLabel.setText("Loading page count\u2026");
        rangeField.setEnabled(false);
        splitBtn.setEnabled(false);

        SwingWorker<Integer, Void> worker = new SwingWorker<>() {
            @Override protected Integer doInBackground() {
                return controller.getPageCount(selectedFile);
            }
            @Override protected void done() {
                try { totalPages = get(); } catch (Exception ex) { totalPages = -1; }
                if (totalPages > 0) {
                    pageCountLabel.setText("Total pages: " + totalPages
                            + "  \u2013  enter ranges to split into separate files");
                    rangeField.setEnabled(true);
                    splitBtn.setEnabled(true);
                } else {
                    pageCountLabel.setText("Could not read page count. Make sure pdftk is installed.");
                    totalPages = -1;
                }
            }
        };
        worker.execute();
    }

    // ------------------------------------------------------------------ split

    private void splitPdf() {
        if (selectedFile == null) {
            JOptionPane.showMessageDialog(this, "Please select an input PDF first.",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String ranges = rangeField.getText().trim();
        if (ranges.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Enter page ranges (e.g. 1-10, 11-20, 21-end).",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        File outputDir = UIHelper.chooseOutputDirectory(this);
        if (outputDir == null) return;

        final File finalDir = outputDir;
        UIHelper.runWithProgress(this, "Splitting PDF",
                () -> controller.split(selectedFile, ranges, finalDir),
                finalDir);
    }
}
