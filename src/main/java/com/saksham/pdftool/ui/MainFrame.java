package com.saksham.pdftool.ui;

import com.saksham.pdftool.controller.PDFController;
import com.saksham.pdftool.util.UIHelper;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;

/**
 * Main application window.
 *
 * <p>Opens on the Home dashboard tab (index 0). All PDFtk operations run on a background
 * thread via {@link UIHelper#runWithProgress} so the UI never freezes.
 */
public class MainFrame extends JFrame {

    private final PDFController controller = new PDFController();
    private JTabbedPane tabbedPane;

    public MainFrame() {
        initializeUI();
    }

    private void initializeUI() {
        setTitle("PDF Utility App");
        setSize(820, 600);
        setMinimumSize(new Dimension(640, 480));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        tabbedPane = new JTabbedPane(JTabbedPane.LEFT);
        tabbedPane.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        // Tab 0 – Home (must be added first so HomePanel.TAB_* indices are correct)
        tabbedPane.addTab("  Home        ", new HomePanel(tabbedPane));
        tabbedPane.addTab("  Merge       ", new MergePanel(controller));
        tabbedPane.addTab("  Split       ", new SplitPanel(controller));
        tabbedPane.addTab("  Encrypt     ", wrapInScroll(createEncryptPanel()));
        tabbedPane.addTab("  Decrypt     ", wrapInScroll(createDecryptPanel()));
        tabbedPane.addTab("  Rotate      ", wrapInScroll(createRotatePanel()));
        tabbedPane.addTab("  Extract     ", wrapInScroll(createExtractPanel()));
        tabbedPane.addTab("  Stamp / BG  ", wrapInScroll(createStampPanel()));
        tabbedPane.addTab("  Delete Pgs  ", new DeletePagesPanel(controller));
        tabbedPane.addTab("  Reorder Pgs ", new ReorderPagesPanel(controller));
        tabbedPane.addTab("  PDF → Image ", new PdfToImagePanel(controller));
        tabbedPane.addTab("  Image → PDF ", new ImageToPdfPanel(controller));
        tabbedPane.addTab("  Compress    ", new CompressPdfPanel(controller));

        add(tabbedPane, BorderLayout.CENTER);
        setVisible(true);
    }

    /** Wrap a simple panel in a centred scroll-pane so it looks tidy at any window size. */
    private JScrollPane wrapInScroll(JPanel panel) {
        JScrollPane sp = new JScrollPane(panel,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(BorderFactory.createEmptyBorder());
        return sp;
    }

    // =====================================================================
    //  Helper: standard panel skeleton (title + GridBagLayout form body)
    // =====================================================================

    private JPanel makeFormPanel(String title) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(new EmptyBorder(24, 32, 24, 32));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        GridBagConstraints gbc = formGbc(0, 0);
        gbc.gridwidth = 3;
        panel.add(titleLabel, gbc);

        return panel;
    }

    /**
     * Standard left-anchored, horizontal-fill GridBagConstraints.
     * Column 1 gets all extra horizontal space (weightx = 1.0).
     */
    private GridBagConstraints formGbc(int col, int row) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx   = col;
        gbc.gridy   = row;
        gbc.insets  = new Insets(8, 8, 8, 8);
        gbc.anchor  = GridBagConstraints.WEST;
        gbc.fill    = GridBagConstraints.HORIZONTAL;
        gbc.weightx = col == 1 ? 1.0 : 0;
        return gbc;
    }

    /** Push content to the top by adding an invisible filler row with weighty=1. */
    private void addVerticalFiller(JPanel panel, int row) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx   = 0;
        gbc.gridy   = row;
        gbc.weighty = 1.0;
        gbc.fill    = GridBagConstraints.VERTICAL;
        panel.add(Box.createVerticalGlue(), gbc);
    }

    // =====================================================================
    //  ENCRYPT
    // =====================================================================

    private JPanel createEncryptPanel() {
        JPanel panel = makeFormPanel("Encrypt PDF");
        GridBagConstraints gbc;

        JLabel fileLabel      = UIHelper.createFileLabel("No file selected");
        JPasswordField passField = new JPasswordField(20);
        JButton selectBtn  = new JButton("Browse\u2026");
        JButton encryptBtn = new JButton("Encrypt PDF");
        encryptBtn.setEnabled(false);

        final File[] selectedFile = {null};

        selectBtn.addActionListener(e -> {
            File f = UIHelper.chooseInputFile(panel);
            if (f != null) {
                selectedFile[0] = f;
                UIHelper.updateFileLabel(fileLabel, f);
                encryptBtn.setEnabled(true);
            }
        });

        encryptBtn.addActionListener(e -> {
            String password = new String(passField.getPassword()).trim();
            if (password.isEmpty()) {
                JOptionPane.showMessageDialog(panel, "Enter a password.",
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }
            File outputFile = UIHelper.chooseSaveFile(panel);
            if (outputFile == null) return;
            final File finalOutput = outputFile;
            UIHelper.runWithProgress(panel, "Encrypting PDF",
                    () -> controller.encrypt(selectedFile[0], finalOutput, password),
                    finalOutput);
        });

        gbc = formGbc(0, 1); panel.add(new JLabel("Input PDF:"), gbc);
        gbc = formGbc(1, 1); panel.add(fileLabel, gbc);
        gbc = formGbc(2, 1); panel.add(selectBtn, gbc);

        gbc = formGbc(0, 2); panel.add(new JLabel("Password:"), gbc);
        gbc = formGbc(1, 2); panel.add(passField, gbc);

        gbc = formGbc(1, 3); gbc.gridwidth = 2; gbc.anchor = GridBagConstraints.EAST;
        panel.add(encryptBtn, gbc);

        addVerticalFiller(panel, 4);
        return panel;
    }

    // =====================================================================
    //  DECRYPT
    // =====================================================================

    private JPanel createDecryptPanel() {
        JPanel panel = makeFormPanel("Decrypt PDF");
        GridBagConstraints gbc;

        JLabel fileLabel      = UIHelper.createFileLabel("No file selected");
        JPasswordField passField = new JPasswordField(20);
        JButton selectBtn  = new JButton("Browse\u2026");
        JButton decryptBtn = new JButton("Decrypt PDF");
        decryptBtn.setEnabled(false);

        final File[] selectedFile = {null};

        selectBtn.addActionListener(e -> {
            File f = UIHelper.chooseInputFile(panel);
            if (f != null) {
                selectedFile[0] = f;
                UIHelper.updateFileLabel(fileLabel, f);
                decryptBtn.setEnabled(true);
            }
        });

        decryptBtn.addActionListener(e -> {
            String password = new String(passField.getPassword()).trim();
            if (password.isEmpty()) {
                JOptionPane.showMessageDialog(panel, "Enter the current password.",
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (!controller.validatePassword(selectedFile[0], password)) {
                JOptionPane.showMessageDialog(panel, "Incorrect password.",
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }
            File outputFile = UIHelper.chooseSaveFile(panel);
            if (outputFile == null) return;
            final File finalOutput = outputFile;
            UIHelper.runWithProgress(panel, "Decrypting PDF",
                    () -> controller.decrypt(selectedFile[0], finalOutput, password),
                    finalOutput);
        });

        gbc = formGbc(0, 1); panel.add(new JLabel("Input PDF:"), gbc);
        gbc = formGbc(1, 1); panel.add(fileLabel, gbc);
        gbc = formGbc(2, 1); panel.add(selectBtn, gbc);

        gbc = formGbc(0, 2); panel.add(new JLabel("Password:"), gbc);
        gbc = formGbc(1, 2); panel.add(passField, gbc);

        gbc = formGbc(1, 3); gbc.gridwidth = 2; gbc.anchor = GridBagConstraints.EAST;
        panel.add(decryptBtn, gbc);

        addVerticalFiller(panel, 4);
        return panel;
    }

    // =====================================================================
    //  ROTATE
    // =====================================================================

    private JPanel createRotatePanel() {
        JPanel panel = makeFormPanel("Rotate Pages");
        GridBagConstraints gbc;

        JLabel fileLabel = UIHelper.createFileLabel("No file selected");
        JButton selectBtn = new JButton("Browse\u2026");
        JButton rotateBtn = new JButton("Rotate PDF");
        rotateBtn.setEnabled(false);

        String[] rotationLabels = {"90\u00b0 Clockwise", "180\u00b0", "270\u00b0 Counter-Clockwise"};
        String[] rotationTokens = {"east", "south", "west"};
        JComboBox<String> rotationCombo = new JComboBox<>(rotationLabels);

        JCheckBox allPagesCheck = new JCheckBox("All pages", true);
        JTextField rangeField   = new JTextField(15);
        rangeField.setEnabled(false);
        rangeField.setToolTipText("e.g. 1-3, 5, 7-9");

        allPagesCheck.addActionListener(e -> rangeField.setEnabled(!allPagesCheck.isSelected()));

        final File[] selectedFile = {null};

        selectBtn.addActionListener(e -> {
            File f = UIHelper.chooseInputFile(panel);
            if (f != null) {
                selectedFile[0] = f;
                UIHelper.updateFileLabel(fileLabel, f);
                rotateBtn.setEnabled(true);
            }
        });

        rotateBtn.addActionListener(e -> {
            String rotation  = rotationTokens[rotationCombo.getSelectedIndex()];
            String pageRange = allPagesCheck.isSelected() ? "" : rangeField.getText().trim();
            if (!allPagesCheck.isSelected() && pageRange.isEmpty()) {
                JOptionPane.showMessageDialog(panel, "Enter a page range (e.g. 1-3, 5, 7-9).",
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }
            File outputFile = UIHelper.chooseSaveFile(panel);
            if (outputFile == null) return;
            final File finalOutput = outputFile;
            UIHelper.runWithProgress(panel, "Rotating pages",
                    () -> controller.rotatePages(selectedFile[0], finalOutput, rotation, pageRange),
                    finalOutput);
        });

        gbc = formGbc(0, 1); panel.add(new JLabel("Input PDF:"), gbc);
        gbc = formGbc(1, 1); panel.add(fileLabel, gbc);
        gbc = formGbc(2, 1); panel.add(selectBtn, gbc);

        gbc = formGbc(0, 2); panel.add(new JLabel("Rotation:"), gbc);
        gbc = formGbc(1, 2); panel.add(rotationCombo, gbc);

        gbc = formGbc(0, 3); gbc.gridwidth = 3;
        panel.add(allPagesCheck, gbc);

        gbc = formGbc(0, 4); panel.add(new JLabel("Page range:"), gbc);
        gbc = formGbc(1, 4); panel.add(rangeField, gbc);

        gbc = formGbc(1, 5); gbc.gridwidth = 2; gbc.anchor = GridBagConstraints.EAST;
        panel.add(rotateBtn, gbc);

        addVerticalFiller(panel, 6);
        return panel;
    }

    // =====================================================================
    //  EXTRACT
    // =====================================================================

    private JPanel createExtractPanel() {
        JPanel panel = makeFormPanel("Extract Pages");
        GridBagConstraints gbc;

        JLabel fileLabel      = UIHelper.createFileLabel("No file selected");
        JTextField rangeField = new JTextField(20);
        rangeField.setToolTipText("e.g. 1-3, 5, 7-9");
        JButton selectBtn  = new JButton("Browse\u2026");
        JButton extractBtn = new JButton("Extract Pages");
        extractBtn.setEnabled(false);

        final File[] selectedFile = {null};

        selectBtn.addActionListener(e -> {
            File f = UIHelper.chooseInputFile(panel);
            if (f != null) {
                selectedFile[0] = f;
                UIHelper.updateFileLabel(fileLabel, f);
                extractBtn.setEnabled(true);
            }
        });

        extractBtn.addActionListener(e -> {
            String pageRange = rangeField.getText().trim();
            if (pageRange.isEmpty()) {
                JOptionPane.showMessageDialog(panel, "Enter a page range (e.g. 1-3, 5, 7-9).",
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }
            File outputFile = UIHelper.chooseSaveFile(panel);
            if (outputFile == null) return;
            final File finalOutput = outputFile;
            UIHelper.runWithProgress(panel, "Extracting pages",
                    () -> controller.extractPages(selectedFile[0], finalOutput, pageRange),
                    finalOutput);
        });

        gbc = formGbc(0, 1); panel.add(new JLabel("Input PDF:"), gbc);
        gbc = formGbc(1, 1); panel.add(fileLabel, gbc);
        gbc = formGbc(2, 1); panel.add(selectBtn, gbc);

        gbc = formGbc(0, 2); panel.add(new JLabel("Pages:"), gbc);
        gbc = formGbc(1, 2); panel.add(rangeField, gbc);

        gbc = formGbc(1, 3); gbc.gridwidth = 2; gbc.anchor = GridBagConstraints.EAST;
        panel.add(extractBtn, gbc);

        addVerticalFiller(panel, 4);
        return panel;
    }

    // =====================================================================
    //  STAMP / BACKGROUND
    // =====================================================================

    private JPanel createStampPanel() {
        JPanel panel = makeFormPanel("Stamp / Background");
        GridBagConstraints gbc;

        JLabel inputLabel = UIHelper.createFileLabel("No input selected");
        JLabel stampLabel = UIHelper.createFileLabel("No stamp/BG selected");
        JButton selectInputBtn = new JButton("Browse\u2026");
        JButton selectStampBtn = new JButton("Browse\u2026");
        JButton applyBtn = new JButton("Apply");
        applyBtn.setEnabled(false);

        JRadioButton stampRadio = new JRadioButton("Stamp (overlay on top)", true);
        JRadioButton bgRadio    = new JRadioButton("Background (placed behind)");
        ButtonGroup modeGroup   = new ButtonGroup();
        modeGroup.add(stampRadio);
        modeGroup.add(bgRadio);

        final File[] inputFile = {null};
        final File[] stampFile = {null};

        selectInputBtn.addActionListener(e -> {
            File f = UIHelper.chooseInputFile(panel);
            if (f != null) {
                inputFile[0] = f;
                UIHelper.updateFileLabel(inputLabel, f);
                if (stampFile[0] != null) applyBtn.setEnabled(true);
            }
        });

        selectStampBtn.addActionListener(e -> {
            File f = UIHelper.chooseInputFile(panel);
            if (f != null) {
                stampFile[0] = f;
                UIHelper.updateFileLabel(stampLabel, f);
                if (inputFile[0] != null) applyBtn.setEnabled(true);
            }
        });

        applyBtn.addActionListener(e -> {
            boolean isStamp = stampRadio.isSelected();
            File outputFile = UIHelper.chooseSaveFile(panel);
            if (outputFile == null) return;
            final File finalOutput = outputFile;
            String desc = isStamp ? "Applying stamp" : "Applying background";
            UIHelper.runWithProgress(panel, desc,
                    () -> controller.stampOrBackground(inputFile[0], stampFile[0], finalOutput, isStamp),
                    finalOutput);
        });

        gbc = formGbc(0, 1); panel.add(new JLabel("Input PDF:"), gbc);
        gbc = formGbc(1, 1); panel.add(inputLabel, gbc);
        gbc = formGbc(2, 1); panel.add(selectInputBtn, gbc);

        gbc = formGbc(0, 2); panel.add(new JLabel("Stamp / BG PDF:"), gbc);
        gbc = formGbc(1, 2); panel.add(stampLabel, gbc);
        gbc = formGbc(2, 2); panel.add(selectStampBtn, gbc);

        JPanel radioPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        radioPanel.setOpaque(false);
        radioPanel.add(stampRadio);
        radioPanel.add(bgRadio);
        gbc = formGbc(0, 3); gbc.gridwidth = 3;
        panel.add(radioPanel, gbc);

        gbc = formGbc(1, 4); gbc.gridwidth = 2; gbc.anchor = GridBagConstraints.EAST;
        panel.add(applyBtn, gbc);

        addVerticalFiller(panel, 5);
        return panel;
    }
}
