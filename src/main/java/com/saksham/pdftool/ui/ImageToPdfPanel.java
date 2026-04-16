package com.saksham.pdftool.ui;

import com.saksham.pdftool.controller.PDFController;
import com.saksham.pdftool.util.UIHelper;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;

public class ImageToPdfPanel extends JPanel {

    private final PDFController controller;
    private File[] selectedImages;

    public ImageToPdfPanel(PDFController controller) {
        this.controller = controller;
        setLayout(new GridBagLayout());
        setBorder(new EmptyBorder(24, 32, 24, 32));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel title = new JLabel("Image to PDF");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 3;
        gbc.weightx = 1.0;
        add(title, gbc);

        JLabel filesLabel = UIHelper.createFileLabel("No images selected");
        JButton browseBtn = new JButton("Select Images…");
        JButton convertBtn = new JButton("Create PDF");
        convertBtn.setEnabled(false);

        gbc.gridwidth = 1;
        gbc.weightx = 0;
        gbc.gridx = 0;
        gbc.gridy = 1;
        add(new JLabel("Images:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        add(filesLabel, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0;
        add(browseBtn, gbc);

        JLabel hint = new JLabel("Tip: selected file order is preserved in the output PDF.");
        hint.setFont(hint.getFont().deriveFont(Font.ITALIC, 11f));
        hint.setForeground(UIManager.getColor("Label.disabledForeground"));
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 3;
        add(hint, gbc);

        gbc.gridx = 1;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.EAST;
        add(convertBtn, gbc);

        GridBagConstraints filler = new GridBagConstraints();
        filler.gridx = 0;
        filler.gridy = 4;
        filler.weighty = 1.0;
        filler.fill = GridBagConstraints.VERTICAL;
        add(Box.createVerticalGlue(), filler);

        browseBtn.addActionListener(e -> {
            File[] files = UIHelper.chooseInputFiles(this);
            if (files != null && files.length > 0) {
                selectedImages = files;
                String text = files.length + " image(s) selected";
                filesLabel.setText(text);
                filesLabel.setFont(filesLabel.getFont().deriveFont(Font.PLAIN));
                convertBtn.setEnabled(true);
            }
        });

        convertBtn.addActionListener(e -> {
            if (selectedImages == null || selectedImages.length == 0) return;
            File outputFile = UIHelper.chooseSaveFile(this);
            if (outputFile == null) return;
            File finalOutput = outputFile;
            UIHelper.runWithProgress(this, "Converting images to PDF",
                    () -> controller.imagesToPdf(selectedImages, finalOutput),
                    finalOutput);
        });
    }
}
