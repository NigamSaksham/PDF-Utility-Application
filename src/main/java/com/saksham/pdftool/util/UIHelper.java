package com.saksham.pdftool.util;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;
import java.util.prefs.Preferences;

/**
 * Shared UI utilities: file choosers (with last-directory memory), background-task runner
 * (SwingWorker + progress dialog), and success/error dialogs.
 */
public final class UIHelper {

    private static final Preferences PREFS = Preferences.userNodeForPackage(UIHelper.class);
    private static final String LAST_DIR_KEY = "last_directory";

    private UIHelper() {}

    // ------------------------------------------------------------------ file choosers

    /** Open a single-file chooser, remembering the last used directory. */
    public static File chooseInputFile(Component parent) {
        JFileChooser chooser = buildChooser(false);
        if (chooser.showOpenDialog(parent) == JFileChooser.APPROVE_OPTION) {
            File f = chooser.getSelectedFile();
            PREFS.put(LAST_DIR_KEY, f.getParent());
            return f;
        }
        return null;
    }

    /** Open a multi-file chooser, remembering the last used directory. */
    public static File[] chooseInputFiles(Component parent) {
        JFileChooser chooser = buildChooser(false);
        chooser.setMultiSelectionEnabled(true);
        if (chooser.showOpenDialog(parent) == JFileChooser.APPROVE_OPTION) {
            File[] files = chooser.getSelectedFiles();
            if (files.length > 0) PREFS.put(LAST_DIR_KEY, files[0].getParent());
            return files;
        }
        return null;
    }

    /** Open a save-file chooser (auto-appends {@code .pdf}), remembering the last used directory. */
    public static File chooseSaveFile(Component parent) {
        JFileChooser chooser = buildChooser(false);
        if (chooser.showSaveDialog(parent) == JFileChooser.APPROVE_OPTION) {
            File f = chooser.getSelectedFile();
            if (!f.getAbsolutePath().toLowerCase().endsWith(".pdf")) {
                f = new File(f.getAbsolutePath() + ".pdf");
            }
            PREFS.put(LAST_DIR_KEY, f.getParent());
            return f;
        }
        return null;
    }

    /** Open a directory chooser, remembering the last used directory. */
    public static File chooseOutputDirectory(Component parent) {
        JFileChooser chooser = buildChooser(true);
        if (chooser.showSaveDialog(parent) == JFileChooser.APPROVE_OPTION) {
            File f = chooser.getSelectedFile();
            PREFS.put(LAST_DIR_KEY, f.getAbsolutePath());
            return f;
        }
        return null;
    }

    private static JFileChooser buildChooser(boolean dirOnly) {
        String lastDir = PREFS.get(LAST_DIR_KEY, null);
        JFileChooser chooser = new JFileChooser(lastDir);
        if (dirOnly) chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        return chooser;
    }

    // ------------------------------------------------------------------ background runner

    /**
     * Run {@code task} on a background thread while showing a modal indeterminate progress dialog.
     * On completion, show a success or error dialog. If successful and {@code outputFile} is not
     * {@code null}, offer an "Open Output Folder" convenience button.
     *
     * @param parent          component used to centre dialogs
     * @param taskDescription short label shown in the progress dialog (e.g. "Merging PDFs")
     * @param task            background work; returns {@code true} on success
     * @param outputFile      output file or directory – used for the "Open Output Folder" button
     */
    public static void runWithProgress(Component parent, String taskDescription,
                                       Supplier<Boolean> task, File outputFile) {
        JDialog progressDialog = createProgressDialog(parent, taskDescription);

        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
            @Override
            protected Boolean doInBackground() {
                return task.get();
            }

            @Override
            protected void done() {
                progressDialog.dispose();
                try {
                    boolean success = get();
                    if (success) {
                        showSuccessDialog(parent, taskDescription, outputFile);
                    } else {
                        JOptionPane.showMessageDialog(parent,
                                taskDescription + " failed.\n\n"
                                        + "Make sure the input file is a valid PDF and is not password-protected.",
                                "Error", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    String msg = cause != null ? cause.getMessage() : ex.getMessage();
                    JOptionPane.showMessageDialog(parent,
                            "Unexpected error: " + msg,
                            "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        };

        // Start worker BEFORE showing the modal dialog so the background thread is running
        // when the EDT enters the nested event loop created by setVisible(true).
        worker.execute();
        progressDialog.setVisible(true);
    }

    // ------------------------------------------------------------------ private helpers

    private static JDialog createProgressDialog(Component parent, String taskDescription) {
        Window window = SwingUtilities.getWindowAncestor(parent);
        JDialog dialog;
        if (window instanceof Frame) {
            dialog = new JDialog((Frame) window, "Processing", true);
        } else if (window instanceof Dialog) {
            dialog = new JDialog((Dialog) window, "Processing", true);
        } else {
            dialog = new JDialog((Frame) null, "Processing", true);
        }
        dialog.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        dialog.setResizable(false);

        JPanel panel = new JPanel(new BorderLayout(16, 16));
        panel.setBorder(BorderFactory.createEmptyBorder(24, 32, 24, 32));

        JLabel label = new JLabel(taskDescription + "\u2026", JLabel.CENTER);
        label.setFont(label.getFont().deriveFont(Font.PLAIN, 14f));
        panel.add(label, BorderLayout.NORTH);

        JProgressBar bar = new JProgressBar();
        bar.setIndeterminate(true);
        bar.setPreferredSize(new Dimension(300, 20));
        panel.add(bar, BorderLayout.CENTER);

        dialog.add(panel);
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        return dialog;
    }

    private static void showSuccessDialog(Component parent, String taskDescription, File outputFile) {
        String message = taskDescription + " completed successfully!";
        if (outputFile == null) {
            JOptionPane.showMessageDialog(parent, message, "Success", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int choice = JOptionPane.showOptionDialog(
                parent,
                message,
                "Success",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.INFORMATION_MESSAGE,
                null,
                new Object[]{"OK", "Open Output Folder"},
                "OK");

        if (choice == 1) {
            File folder = outputFile.isDirectory() ? outputFile : outputFile.getParentFile();
            openFolder(parent, folder);
        }
    }

    private static void openFolder(Component parent, File folder) {
        try {
            Desktop.getDesktop().open(folder);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(parent,
                    "Could not open folder: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ------------------------------------------------------------------ widget factories

    /** Create a short, truncated display name for a file with a full-path tooltip. */
    public static JLabel createFileLabel(String placeholder) {
        JLabel label = new JLabel(placeholder);
        label.setFont(label.getFont().deriveFont(Font.ITALIC));
        return label;
    }

    /** Update a file label with the selected file, truncating long names but keeping the tooltip. */
    public static void updateFileLabel(JLabel label, File file) {
        String name = file.getName();
        label.setToolTipText(file.getAbsolutePath());
        label.setText(name.length() > 40 ? name.substring(0, 37) + "..." : name);
        label.setFont(label.getFont().deriveFont(Font.PLAIN));
    }
}
