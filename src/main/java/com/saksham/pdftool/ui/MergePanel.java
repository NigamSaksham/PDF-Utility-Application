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
 * Panel for merging multiple PDFs into one output file.
 *
 * <p>Files can be added via the "Add PDFs…" button and reordered before merging:
 * <ul>
 *   <li>Drag-and-drop reordering within the list</li>
 *   <li>"Move Up" / "Move Down" buttons for keyboard-friendly access</li>
 *   <li>"Remove" button to remove the selected file from the list</li>
 * </ul>
 *
 * On merge the panel calls:
 * <pre>pdftk file1.pdf file2.pdf … cat output merged.pdf</pre>
 */
public class MergePanel extends JPanel {

    private final PDFController controller;

    private final DefaultListModel<File> listModel = new DefaultListModel<>();
    private final JList<File> fileList;
    private final JButton addBtn;
    private final JButton removeBtn;
    private final JButton moveUpBtn;
    private final JButton moveDownBtn;
    private final JButton mergeBtn;

    public MergePanel(PDFController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(0, 12));
        setBorder(new EmptyBorder(24, 32, 24, 32));

        // ---- Top area: title + add button ----
        JPanel topPanel = new JPanel(new GridBagLayout());
        topPanel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets  = new Insets(4, 6, 4, 6);
        gbc.anchor  = GridBagConstraints.WEST;
        gbc.fill    = GridBagConstraints.HORIZONTAL;

        JLabel title = new JLabel("Merge PDFs");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2; gbc.weightx = 1.0;
        topPanel.add(title, gbc);

        JLabel hint = new JLabel("Add PDFs, drag rows or use the buttons to set the merge order, then click Merge.");
        hint.setFont(hint.getFont().deriveFont(Font.ITALIC, 12f));
        hint.setForeground(UIManager.getColor("Label.disabledForeground"));
        gbc.gridx = 0; gbc.gridy = 1; gbc.gridwidth = 2;
        topPanel.add(hint, gbc);

        add(topPanel, BorderLayout.NORTH);

        // ---- Centre: file list ----
        fileList = new JList<>(listModel);
        fileList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        fileList.setFixedCellHeight(28);
        fileList.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        fileList.setCellRenderer(new FileListCellRenderer());

        // Enable built-in drag-and-drop
        fileList.setDragEnabled(true);
        fileList.setDropMode(DropMode.INSERT);
        fileList.setTransferHandler(new FileReorderTransferHandler());

        JScrollPane scroll = new JScrollPane(fileList);
        scroll.setBorder(BorderFactory.createTitledBorder("Files to merge  (drag to reorder)"));
        add(scroll, BorderLayout.CENTER);

        // ---- Bottom: controls ----
        JPanel bottomPanel = new JPanel(new BorderLayout(0, 4));
        bottomPanel.setOpaque(false);

        JPanel btnLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btnLeft.setOpaque(false);
        addBtn      = new JButton("Add PDFs\u2026");
        removeBtn   = new JButton("Remove");
        moveUpBtn   = new JButton("\u25b2 Move Up");
        moveDownBtn = new JButton("\u25bc Move Down");
        removeBtn.setEnabled(false);
        moveUpBtn.setEnabled(false);
        moveDownBtn.setEnabled(false);
        btnLeft.add(addBtn);
        btnLeft.add(removeBtn);
        btnLeft.add(moveUpBtn);
        btnLeft.add(moveDownBtn);

        JPanel btnRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnRight.setOpaque(false);
        mergeBtn = new JButton("Merge PDFs");
        mergeBtn.setEnabled(false);
        btnRight.add(mergeBtn);

        bottomPanel.add(btnLeft,  BorderLayout.WEST);
        bottomPanel.add(btnRight, BorderLayout.EAST);
        add(bottomPanel, BorderLayout.SOUTH);

        // ---- Wire listeners ----
        addBtn.addActionListener(e -> addFiles());
        removeBtn.addActionListener(e -> removeSelected());
        moveUpBtn.addActionListener(e -> moveSelected(-1));
        moveDownBtn.addActionListener(e -> moveSelected(+1));
        mergeBtn.addActionListener(e -> mergePdfs());

        fileList.addListSelectionListener(e -> updateButtonStates());
    }

    // ------------------------------------------------------------------ helpers

    private void updateButtonStates() {
        int idx  = fileList.getSelectedIndex();
        int size = listModel.getSize();
        removeBtn.setEnabled(idx >= 0);
        moveUpBtn.setEnabled(idx > 0);
        moveDownBtn.setEnabled(idx >= 0 && idx < size - 1);
        mergeBtn.setEnabled(size >= 2);
    }

    // ------------------------------------------------------------------ actions

    private void addFiles() {
        File[] files = UIHelper.chooseInputFiles(this);
        if (files == null || files.length == 0) return;
        for (File f : files) {
            listModel.addElement(f);
        }
        updateButtonStates();
    }

    private void removeSelected() {
        int idx = fileList.getSelectedIndex();
        if (idx < 0) return;
        listModel.remove(idx);
        int newSize = listModel.getSize();
        if (newSize > 0) {
            fileList.setSelectedIndex(Math.min(idx, newSize - 1));
        }
        updateButtonStates();
    }

    private void moveSelected(int delta) {
        int idx    = fileList.getSelectedIndex();
        int newIdx = idx + delta;
        if (newIdx < 0 || newIdx >= listModel.getSize()) return;
        File item = listModel.get(idx);
        listModel.remove(idx);
        listModel.add(newIdx, item);
        fileList.setSelectedIndex(newIdx);
    }

    private void mergePdfs() {
        if (listModel.getSize() < 2) {
            JOptionPane.showMessageDialog(this, "Please add at least two PDF files.",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        File[] files = new File[listModel.getSize()];
        for (int i = 0; i < listModel.getSize(); i++) {
            files[i] = listModel.get(i);
        }

        File outputFile = UIHelper.chooseSaveFile(this);
        if (outputFile == null) return;

        final File finalOutput = outputFile;
        UIHelper.runWithProgress(this, "Merging PDFs",
                () -> controller.merge(files, finalOutput.getAbsolutePath()),
                finalOutput);
    }

    // ------------------------------------------------------------------ cell renderer

    /** Renders a File entry showing only its name (with full path as tooltip). */
    private static final class FileListCellRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value,
                int index, boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            if (value instanceof File f) {
                setText((index + 1) + ".  " + f.getName());
                setToolTipText(f.getAbsolutePath());
            }
            return this;
        }
    }

    // ------------------------------------------------------------------ drag-and-drop

    /** TransferHandler that enables within-list drag-and-drop reordering. */
    private static final class FileReorderTransferHandler extends TransferHandler {

        @Override
        public int getSourceActions(JComponent c) {
            return MOVE;
        }

        @Override
        protected Transferable createTransferable(JComponent c) {
            @SuppressWarnings("unchecked")
            JList<File> list = (JList<File>) c;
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

            JList<File> list = (JList<File>) support.getComponent();
            DefaultListModel<File> model = (DefaultListModel<File>) list.getModel();
            JList.DropLocation dl = (JList.DropLocation) support.getDropLocation();

            int dropIndex = dl.getIndex();
            if (dropIndex < 0) dropIndex = model.getSize();

            try {
                String raw = (String) support.getTransferable()
                        .getTransferData(DataFlavor.stringFlavor);
                int fromIndex = Integer.parseInt(raw.trim());
                if (fromIndex < 0 || fromIndex >= model.getSize()) return false;

                File item = model.getElementAt(fromIndex);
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
