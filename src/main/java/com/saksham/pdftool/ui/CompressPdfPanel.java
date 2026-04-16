package com.saksham.pdftool.ui;

import com.saksham.pdftool.controller.PDFController;
import com.saksham.pdftool.util.UIHelper;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;

public class CompressPdfPanel extends JPanel {

    private final PDFController controller;
    private File selectedFile;

    public CompressPdfPanel(PDFController controller) {
        this.controller = controller;
        setLayout(new GridBagLayout());
        setBorder(new EmptyBorder(24, 32, 24, 32));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel title = new JLabel("Compress PDF");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 3;
        gbc.weightx = 1.0;
        add(title, gbc);

        JLabel fileLabel = UIHelper.createFileLabel("No file selected");
        JButton browseBtn = new JButton("Browse…");
        JButton compressBtn = new JButton("Compress PDF");
        compressBtn.setEnabled(false);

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

        JLabel note = new JLabel("Creates a new compressed copy of the selected PDF.");
        note.setFont(note.getFont().deriveFont(Font.ITALIC, 11f));
        note.setForeground(UIManager.getColor("Label.disabledForeground"));
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 3;
        add(note, gbc);

        gbc.gridx = 1;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.EAST;
        add(compressBtn, gbc);

        GridBagConstraints filler = new GridBagConstraints();
        filler.gridx = 0;
        filler.gridy = 4;
        filler.weighty = 1.0;
        filler.fill = GridBagConstraints.VERTICAL;
        add(Box.createVerticalGlue(), filler);

        browseBtn.addActionListener(e -> {
            File file = UIHelper.chooseInputFile(this);
            if (file != null) {
                selectedFile = file;
                UIHelper.updateFileLabel(fileLabel, file);
                compressBtn.setEnabled(true);
            }
        });

        compressBtn.addActionListener(e -> {
            if (selectedFile == null) return;
            File outputFile = UIHelper.chooseSaveFile(this);
            if (outputFile == null) return;
            File finalOutput = outputFile;
            UIHelper.runWithProgress(this, "Compressing PDF",
                    () -> controller.compressPdf(selectedFile, finalOutput),
                    finalOutput);
        });
    }
}
