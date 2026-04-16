package com.saksham.pdftool.ui;

import com.saksham.pdftool.controller.PDFController;
import com.saksham.pdftool.util.PageRangeUtils;
import com.saksham.pdftool.util.UIHelper;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;
import java.util.SortedSet;

/**
 * Panel for deleting a range of pages from a PDF.
 *
 * <p>The user specifies which pages to <em>delete</em> (e.g. {@code 1-3, 5, 7-9}).
 * The panel computes the pages to <em>keep</em> and calls:
 * <pre>pdftk input.pdf cat &lt;keptPagesSpec&gt; output output.pdf</pre>
 */
public class DeletePagesPanel extends JPanel {

    private final PDFController controller;

    private File selectedFile;
    private int totalPages = -1;

    private final JLabel fileLabel;
    private final JLabel pageCountLabel;
    private final JTextField deleteRangeField;
    private final JButton loadBtn;
    private final JButton deleteBtn;

    public DeletePagesPanel(PDFController controller) {
        this.controller = controller;
        setLayout(new GridBagLayout());
        setBorder(new EmptyBorder(24, 32, 24, 32));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets   = new Insets(8, 8, 8, 8);
        gbc.anchor   = GridBagConstraints.WEST;
        gbc.fill     = GridBagConstraints.HORIZONTAL;

        // ----- Row 0: title -----
        JLabel title = new JLabel("Delete Pages");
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

        loadBtn = new JButton("Browse…");
        gbc.gridx = 2; gbc.weightx = 0;
        add(loadBtn, gbc);

        // ----- Row 2: page count info -----
        pageCountLabel = new JLabel(" ");
        pageCountLabel.setFont(pageCountLabel.getFont().deriveFont(Font.ITALIC, 12f));
        pageCountLabel.setForeground(UIManager.getColor("Label.disabledForeground"));
        gbc.gridx = 1; gbc.gridy = 2; gbc.gridwidth = 2;
        add(pageCountLabel, gbc);

        // ----- Row 3: pages to delete -----
        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = 3;
        add(new JLabel("Pages to delete:"), gbc);

        deleteRangeField = new JTextField(20);
        deleteRangeField.setToolTipText("e.g. 1-3, 5, 7-9");
        deleteRangeField.setEnabled(false);
        gbc.gridx = 1; gbc.weightx = 1.0;
        add(deleteRangeField, gbc);

        JLabel hint = new JLabel("e.g.  1-3, 5, 7-9");
        hint.setFont(hint.getFont().deriveFont(Font.ITALIC, 11f));
        hint.setForeground(UIManager.getColor("Label.disabledForeground"));
        gbc.gridx = 2; gbc.weightx = 0;
        add(hint, gbc);

        // ----- Row 4: delete button -----
        deleteBtn = new JButton("Delete Pages");
        deleteBtn.setEnabled(false);
        gbc.gridx = 1; gbc.gridy = 4; gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.EAST;
        add(deleteBtn, gbc);

        // ----- Filler: push content to top -----
        GridBagConstraints filler = new GridBagConstraints();
        filler.gridx = 0; filler.gridy = 5;
        filler.weighty = 1.0;
        filler.fill = GridBagConstraints.VERTICAL;
        add(Box.createVerticalGlue(), filler);

        // ----- Listeners -----
        loadBtn.addActionListener(e -> browseInputFile());
        deleteBtn.addActionListener(e -> deletePages());
    }

    private void browseInputFile() {
        File f = UIHelper.chooseInputFile(this);
        if (f == null) return;
        selectedFile = f;
        UIHelper.updateFileLabel(fileLabel, f);
        pageCountLabel.setText("Loading page count…");
        deleteBtn.setEnabled(false);
        deleteRangeField.setEnabled(false);

        // Get page count in background so the UI stays responsive
        SwingWorker<Integer, Void> worker = new SwingWorker<>() {
            @Override protected Integer doInBackground() {
                return controller.getPageCount(selectedFile);
            }
            @Override protected void done() {
                try {
                    totalPages = get();
                } catch (Exception ex) {
                    totalPages = -1;
                }
                if (totalPages > 0) {
                    pageCountLabel.setText("Total pages: " + totalPages);
                    deleteRangeField.setEnabled(true);
                    deleteBtn.setEnabled(true);
                } else {
                    pageCountLabel.setText("Could not read page count. Make sure pdftk is installed.");
                    totalPages = -1;
                }
            }
        };
        worker.execute();
    }

    private void deletePages() {
        if (selectedFile == null) {
            JOptionPane.showMessageDialog(this, "Please select an input PDF first.",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (totalPages <= 0) {
            JOptionPane.showMessageDialog(this, "Page count unavailable. Cannot proceed.",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String deleteSpec = deleteRangeField.getText().trim();
        String error = PageRangeUtils.validateDeleteSpec(deleteSpec, totalPages);
        if (error != null) {
            JOptionPane.showMessageDialog(this, error, "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        SortedSet<Integer> toDelete = PageRangeUtils.parseRangeSpec(deleteSpec, totalPages);
        String keptSpec = PageRangeUtils.computeKeptPagesSpec(toDelete, totalPages);

        File outputFile = UIHelper.chooseSaveFile(this);
        if (outputFile == null) return;

        final File finalOutput = outputFile;
        UIHelper.runWithProgress(this, "Deleting pages",
                () -> controller.deletePages(selectedFile, finalOutput, keptSpec),
                finalOutput);
    }
}
