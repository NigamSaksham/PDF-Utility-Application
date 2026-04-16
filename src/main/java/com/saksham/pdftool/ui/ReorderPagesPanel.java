package com.saksham.pdftool.ui;

import com.saksham.pdftool.controller.PDFController;
import com.saksham.pdftool.util.UIHelper;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Panel for interactively reordering pages in a PDF.
 *
 * <p>After loading a PDF the user sees a numbered page list that supports:
 * <ul>
 *   <li>Drag-and-drop reordering within the list</li>
 *   <li>"Move Up" / "Move Down" buttons for keyboard-friendly access</li>
 *   <li>"Reset Order" to restore the original order</li>
 * </ul>
 *
 * On save the panel calls:
 * <pre>pdftk input.pdf cat &lt;orderSpec&gt; output output.pdf</pre>
 */
public class ReorderPagesPanel extends JPanel {

    private final PDFController controller;

    private File selectedFile;
    private int totalPages = -1;

    private final JLabel fileLabel;
    private final JLabel pageCountLabel;
    private final DefaultListModel<String> listModel = new DefaultListModel<>();
    private final JList<String> pageList;
    private final JButton loadBtn;
    private final JButton moveUpBtn;
    private final JButton moveDownBtn;
    private final JButton resetBtn;
    private final JButton saveBtn;

    public ReorderPagesPanel(PDFController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(0, 12));
        setBorder(new EmptyBorder(24, 32, 24, 32));

        // ---- Top area: file selection ----
        JPanel topPanel = new JPanel(new GridBagLayout());
        topPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill   = GridBagConstraints.HORIZONTAL;

        JLabel title = new JLabel("Reorder Pages");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 3; gbc.weightx = 1.0;
        topPanel.add(title, gbc);

        gbc.gridwidth = 1; gbc.weightx = 0;
        gbc.gridx = 0; gbc.gridy = 1;
        topPanel.add(new JLabel("Input PDF:"), gbc);

        fileLabel = UIHelper.createFileLabel("No file selected");
        gbc.gridx = 1; gbc.weightx = 1.0;
        topPanel.add(fileLabel, gbc);

        loadBtn = new JButton("Load PDF…");
        gbc.gridx = 2; gbc.weightx = 0;
        topPanel.add(loadBtn, gbc);

        pageCountLabel = new JLabel(" ");
        pageCountLabel.setFont(pageCountLabel.getFont().deriveFont(Font.ITALIC, 12f));
        pageCountLabel.setForeground(UIManager.getColor("Label.disabledForeground"));
        gbc.gridx = 1; gbc.gridy = 2; gbc.gridwidth = 2;
        topPanel.add(pageCountLabel, gbc);

        add(topPanel, BorderLayout.NORTH);

        // ---- Centre: page list ----
        pageList = new JList<>(listModel);
        pageList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        pageList.setFixedCellHeight(28);
        pageList.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        // Enable built-in drag-and-drop
        pageList.setDragEnabled(true);
        pageList.setDropMode(DropMode.INSERT);
        pageList.setTransferHandler(new PageReorderTransferHandler());

        JScrollPane scroll = new JScrollPane(pageList);
        scroll.setBorder(BorderFactory.createTitledBorder("Page Order  (drag to reorder)"));
        add(scroll, BorderLayout.CENTER);

        // ---- Bottom: controls ----
        JPanel bottomPanel = new JPanel(new BorderLayout(0, 0));
        bottomPanel.setOpaque(false);

        // Move Up / Down / Reset
        JPanel btnLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btnLeft.setOpaque(false);
        moveUpBtn   = new JButton("▲ Move Up");
        moveDownBtn = new JButton("▼ Move Down");
        resetBtn    = new JButton("↺ Reset Order");
        moveUpBtn.setEnabled(false);
        moveDownBtn.setEnabled(false);
        resetBtn.setEnabled(false);
        btnLeft.add(moveUpBtn);
        btnLeft.add(moveDownBtn);
        btnLeft.add(resetBtn);

        // Save
        JPanel btnRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnRight.setOpaque(false);
        saveBtn = new JButton("Save Reordered PDF…");
        saveBtn.setEnabled(false);
        btnRight.add(saveBtn);

        bottomPanel.add(btnLeft,  BorderLayout.WEST);
        bottomPanel.add(btnRight, BorderLayout.EAST);
        add(bottomPanel, BorderLayout.SOUTH);

        // ---- Wire listeners ----
        loadBtn.addActionListener(e -> loadPdf());
        moveUpBtn.addActionListener(e -> moveSelected(-1));
        moveDownBtn.addActionListener(e -> moveSelected(+1));
        resetBtn.addActionListener(e -> resetOrder());
        saveBtn.addActionListener(e -> savePdf());

        pageList.addListSelectionListener(e -> {
            int idx = pageList.getSelectedIndex();
            moveUpBtn.setEnabled(idx > 0);
            moveDownBtn.setEnabled(idx >= 0 && idx < listModel.getSize() - 1);
        });
    }

    // ------------------------------------------------------------------ load

    private void loadPdf() {
        File f = UIHelper.chooseInputFile(this);
        if (f == null) return;
        selectedFile = f;
        UIHelper.updateFileLabel(fileLabel, f);
        pageCountLabel.setText("Loading page count…");
        listModel.clear();
        saveBtn.setEnabled(false);
        resetBtn.setEnabled(false);
        moveUpBtn.setEnabled(false);
        moveDownBtn.setEnabled(false);

        SwingWorker<Integer, Void> worker = new SwingWorker<>() {
            @Override protected Integer doInBackground() {
                return controller.getPageCount(selectedFile);
            }
            @Override protected void done() {
                try { totalPages = get(); } catch (Exception ex) { totalPages = -1; }
                if (totalPages > 0) {
                    pageCountLabel.setText("Total pages: " + totalPages
                            + "  –  drag rows or use the buttons to reorder");
                    populateList();
                    saveBtn.setEnabled(true);
                    resetBtn.setEnabled(true);
                } else {
                    pageCountLabel.setText("Could not read page count. Make sure pdftk is installed.");
                    totalPages = -1;
                }
            }
        };
        worker.execute();
    }

    private void populateList() {
        listModel.clear();
        for (int i = 1; i <= totalPages; i++) {
            listModel.addElement("Page " + i);
        }
    }

    // ------------------------------------------------------------------ reorder

    private void moveSelected(int delta) {
        int idx = pageList.getSelectedIndex();
        int newIdx = idx + delta;
        if (newIdx < 0 || newIdx >= listModel.getSize()) return;
        String item = listModel.get(idx);
        listModel.remove(idx);
        listModel.add(newIdx, item);
        pageList.setSelectedIndex(newIdx);
    }

    private void resetOrder() {
        if (totalPages > 0) {
            populateList();
        }
    }

    // ------------------------------------------------------------------ save

    private void savePdf() {
        if (selectedFile == null || listModel.isEmpty()) return;

        List<Integer> pageOrder = new ArrayList<>(listModel.getSize());
        for (int i = 0; i < listModel.getSize(); i++) {
            String entry = listModel.get(i);                   // "Page N"
            String[] parts = entry.split(" ", 2);
            if (parts.length < 2) continue; // skip malformed entries
            try {
                pageOrder.add(Integer.parseInt(parts[1].trim()));
            } catch (NumberFormatException ex) {
                // skip entries that don't contain a valid page number
            }
        }

        File outputFile = UIHelper.chooseSaveFile(this);
        if (outputFile == null) return;

        final File finalOutput = outputFile;
        UIHelper.runWithProgress(this, "Reordering pages",
                () -> controller.reorderPages(selectedFile, finalOutput, pageOrder),
                finalOutput);
    }

    // ------------------------------------------------------------------ drag-and-drop

    /** TransferHandler that enables within-list drag-and-drop reordering. */
    private static final class PageReorderTransferHandler extends TransferHandler {

        @Override
        public int getSourceActions(JComponent c) {
            return MOVE;
        }

        @Override
        protected Transferable createTransferable(JComponent c) {
            @SuppressWarnings("unchecked")
            JList<String> list = (JList<String>) c;
            int index = list.getSelectedIndex();
            if (index < 0) return null;
            return new StringSelection(String.valueOf(index));
        }

        @Override
        protected void exportDone(JComponent source, Transferable data, int action) {
            // Removal is handled inside importData; nothing extra needed here.
        }

        @Override
        public boolean canImport(TransferSupport support) {
            return support.isDataFlavorSupported(DataFlavor.stringFlavor);
        }

        @Override
        @SuppressWarnings("unchecked")
        public boolean importData(TransferSupport support) {
            if (!canImport(support)) return false;

            JList<String> list = (JList<String>) support.getComponent();
            DefaultListModel<String> model = (DefaultListModel<String>) list.getModel();
            JList.DropLocation dl = (JList.DropLocation) support.getDropLocation();

            int dropIndex = dl.getIndex();
            if (dropIndex < 0) dropIndex = model.getSize();

            try {
                String raw = (String) support.getTransferable()
                        .getTransferData(DataFlavor.stringFlavor);
                int fromIndex = Integer.parseInt(raw.trim());
                if (fromIndex < 0 || fromIndex >= model.getSize()) return false;

                String item = model.getElementAt(fromIndex);
                model.remove(fromIndex);
                if (dropIndex > fromIndex) dropIndex--;
                dropIndex = Math.min(dropIndex, model.getSize());
                model.add(dropIndex, item);
                list.setSelectedIndex(dropIndex);
                return true;
            } catch (Exception e) {
                return false;
            }
        }
    }
}
