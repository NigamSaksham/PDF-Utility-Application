package com.saksham.pdftool.ui;

import com.saksham.pdftool.controller.PDFController;
import com.saksham.pdftool.util.UIHelper;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;

public class PdfToImagePanel extends JPanel {

    private final PDFController controller;
    private File selectedFile;

    public PdfToImagePanel(PDFController controller) {
        this.controller = controller;
        setLayout(new GridBagLayout());
        setBorder(new EmptyBorder(24, 32, 24, 32));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel title = new JLabel("PDF to Image");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 3;
        gbc.weightx = 1.0;
        add(title, gbc);

        JLabel fileLabel = UIHelper.createFileLabel("No file selected");
        JButton browseBtn = new JButton("Browse…");
        JButton convertBtn = new JButton("Convert");
        convertBtn.setEnabled(false);

        gbc.gridwidth = 1;
        gbc.weightx = 0;
        gbc.gridx = 0;
        gbc.gridy = 1;
        add(new JLabel("Input PDF:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        add(fileLabel, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0;
        add(browseBtn, gbc);

        JComboBox<String> formatCombo = new JComboBox<>(new String[]{"jpg", "png"});
        JTextField dpiField = new JTextField("150", 6);

        gbc.gridx = 0;
        gbc.gridy = 2;
        add(new JLabel("Format:"), gbc);
        gbc.gridx = 1;
        add(formatCombo, gbc);

        gbc.gridx = 0;
        gbc.gridy = 3;
        add(new JLabel("DPI:"), gbc);
        gbc.gridx = 1;
        add(dpiField, gbc);

        gbc.gridx = 1;
        gbc.gridy = 4;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.EAST;
        add(convertBtn, gbc);

        GridBagConstraints filler = new GridBagConstraints();
        filler.gridx = 0;
        filler.gridy = 5;
        filler.weighty = 1.0;
        filler.fill = GridBagConstraints.VERTICAL;
        add(Box.createVerticalGlue(), filler);

        browseBtn.addActionListener(e -> {
            File file = UIHelper.chooseInputFile(this);
            if (file != null) {
                selectedFile = file;
                UIHelper.updateFileLabel(fileLabel, file);
                convertBtn.setEnabled(true);
            }
        });

        convertBtn.addActionListener(e -> {
            if (selectedFile == null) return;

            int dpi;
            try {
                dpi = Integer.parseInt(dpiField.getText().trim());
                if (dpi < 72) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "DPI must be a number >= 72.",
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }

            File outputDir = UIHelper.chooseOutputDirectory(this);
            if (outputDir == null) return;

            String format = (String) formatCombo.getSelectedItem();
            File finalDir = outputDir;
            UIHelper.runWithProgress(this, "Converting PDF to images",
                    () -> controller.pdfToImages(selectedFile, finalDir, format, dpi),
                    finalDir);
        });
    }
}
