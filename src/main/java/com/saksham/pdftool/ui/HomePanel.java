package com.saksham.pdftool.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Dashboard panel shown on first launch.
 * Displays all features as clickable cards; clicking a card switches to the corresponding tab.
 */
public class HomePanel extends JPanel {

    /** Tab-index constants – must match the order added in {@link MainFrame}. */
    public static final int TAB_HOME     = 0;
    public static final int TAB_MERGE    = 1;
    public static final int TAB_SPLIT    = 2;
    public static final int TAB_ENCRYPT  = 3;
    public static final int TAB_DECRYPT  = 4;
    public static final int TAB_ROTATE   = 5;
    public static final int TAB_EXTRACT  = 6;
    public static final int TAB_STAMP    = 7;
    public static final int TAB_DELETE   = 8;
    public static final int TAB_REORDER  = 9;
    public static final int TAB_PDF_TO_IMAGE = 10;
    public static final int TAB_IMAGE_TO_PDF = 11;
    public static final int TAB_COMPRESS = 12;

    private static final Object[][] FEATURES = {
        {"📄", "Merge", "Combine multiple PDFs\ninto a single document", TAB_MERGE},
        {"✂️", "Split", "Split a PDF into\nmultiple files by range", TAB_SPLIT},
        {"🔒", "Encrypt", "Password-protect\na PDF file", TAB_ENCRYPT},
        {"🔓", "Decrypt", "Remove password\nprotection from a PDF", TAB_DECRYPT},
        {"🔄", "Rotate", "Rotate all or specific\npages in a PDF", TAB_ROTATE},
        {"📋", "Extract", "Copy specific pages\ninto a new PDF", TAB_EXTRACT},
        {"🖼️", "Stamp / BG", "Apply a stamp or\nbackground to every page", TAB_STAMP},
        {"🗑️", "Delete Pages", "Remove unwanted pages\nfrom a PDF", TAB_DELETE},
        {"↕️", "Reorder Pages", "Drag-and-drop to\nreorder PDF pages", TAB_REORDER},
        {"🖼️", "PDF to Image", "Convert PDF pages\nto JPG/PNG images", TAB_PDF_TO_IMAGE},
        {"🧾", "Image to PDF", "Combine images into\na single PDF file", TAB_IMAGE_TO_PDF},
        {"🗜️", "Compress PDF", "Reduce file size\nby re-saving with compression", TAB_COMPRESS},
    };

    public HomePanel(JTabbedPane tabs) {
        setLayout(new BorderLayout(0, 16));
        setBorder(new EmptyBorder(24, 32, 24, 32));

        // Header
        JLabel title = new JLabel("PDF Utility App", JLabel.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 26));
        JLabel credit = new JLabel("Created by Saksham Nigam", JLabel.CENTER);
        credit.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        credit.setForeground(UIManager.getColor("Label.disabledForeground"));
        JLabel subtitle = new JLabel("Select a feature to get started", JLabel.CENTER);
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        subtitle.setForeground(UIManager.getColor("Label.disabledForeground"));

        Box header = Box.createVerticalBox();
        title.setAlignmentX(CENTER_ALIGNMENT);
        credit.setAlignmentX(CENTER_ALIGNMENT);
        subtitle.setAlignmentX(CENTER_ALIGNMENT);
        header.add(title);
        header.add(credit);
        header.add(Box.createVerticalStrut(6));
        header.add(subtitle);
        add(header, BorderLayout.NORTH);

        // Feature grid (3 columns)
        JPanel grid = new JPanel(new GridLayout(0, 3, 16, 16));
        grid.setOpaque(false);

        for (Object[] feature : FEATURES) {
            String emoji  = (String) feature[0];
            String name   = (String) feature[1];
            String desc   = (String) feature[2];
            int tabIndex  = (int)    feature[3];
            grid.add(createCard(emoji, name, desc, tabs, tabIndex));
        }

        JScrollPane scroll = new JScrollPane(grid,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setOpaque(false);
        scroll.setOpaque(false);
        add(scroll, BorderLayout.CENTER);
    }

    private JPanel createCard(String emoji, String name, String desc,
                               JTabbedPane tabs, int tabIndex) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UIManager.getColor("Component.borderColor"), 1, true),
                new EmptyBorder(16, 16, 16, 16)));
        card.setOpaque(true);
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JLabel iconLabel = new JLabel(emoji, JLabel.CENTER);
        iconLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 32));
        iconLabel.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));

        JLabel nameLabel = new JLabel(name, JLabel.CENTER);
        nameLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));

        // Multi-line description via HTML
        String htmlDesc = "<html><center>" + desc.replace("\n", "<br>") + "</center></html>";
        JLabel descLabel = new JLabel(htmlDesc, JLabel.CENTER);
        descLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        descLabel.setForeground(UIManager.getColor("Label.disabledForeground"));

        JPanel textPanel = new JPanel(new BorderLayout(0, 4));
        textPanel.setOpaque(false);
        textPanel.add(nameLabel, BorderLayout.NORTH);
        textPanel.add(descLabel, BorderLayout.CENTER);

        card.add(iconLabel, BorderLayout.NORTH);
        card.add(textPanel, BorderLayout.CENTER);

        // Hover effect
        Color normal = card.getBackground();
        Color hover  = normal.brighter();

        card.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseEntered(java.awt.event.MouseEvent e) {
                card.setBackground(hover);
            }
            @Override public void mouseExited(java.awt.event.MouseEvent e) {
                card.setBackground(normal);
            }
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                tabs.setSelectedIndex(tabIndex);
            }
        });

        return card;
    }
}
