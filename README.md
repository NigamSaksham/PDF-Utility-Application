# PDF Utility App

A Java Swing desktop application for common PDF operations.

It provides a simple GUI for tasks like merge, split, rotate, reorder/delete/extract pages, PDF to image conversion, image to PDF conversion, and PDF compression.

---

## Quick Download (End Users)

### Windows (recommended)

1. Go to the repository **Releases** page.
2. Download `PDF-Utility-App-<version>.exe` (or `PDF-Utility-App-<version>-windows-x64.zip`).
3. Run the installer / app.

**No Maven is required** to use the Windows `.exe` from Releases.

### Cross-platform JAR

1. Go to the repository **Releases** page.
2. Download `PDF-Utility-App-<version>.jar`.
3. Ensure **Java 17+** is installed.
4. Run:

```bash
java -jar PDF-Utility-App-<version>.jar
```

---

## Tech Stack

- **Java Swing** UI
- **Apache PDFBox** (all PDF operations: merge/split/encrypt/decrypt/rotate/extract/stamp/background/reorder/delete/PDF ↔ image/compression)
- **FlatLaf** (modern Swing look & feel)
- **Maven** (build from source)

---

## Prerequisites (Build from Source)

- **JDK 17+** (matches the current Maven compiler target)
- **Maven 3.8+** (recommended)

---

## Features

UI panels currently present under `src/main/java/com/saksham/pdftool/ui/`:

- **Home dashboard** with feature shortcuts (`HomePanel`)
- **Merge PDFs** (`MergePanel`)
- **Split PDF by ranges** (e.g. `1-3, 4-6, 7-end`) (`SplitPanel`)
- **Encrypt PDF** (`MainFrame#createEncryptPanel`)
- **Decrypt PDF** (`MainFrame#createDecryptPanel`)
- **Rotate pages** (`MainFrame#createRotatePanel`)
- **Extract pages** (`MainFrame#createExtractPanel`)
- **Stamp/Background** (`MainFrame#createStampPanel`)
- **Delete pages** by specifying pages to delete (e.g. `1-3, 5, 7-9`) (`DeletePagesPanel`)
- **Reorder pages** (drag-and-drop + move up/down + reset) (`ReorderPagesPanel`)
- **PDF → Image** (JPG/PNG, configurable DPI) (`PdfToImagePanel`)
- **Image → PDF** (multiple images into one PDF) (`ImageToPdfPanel`)
- **Compress PDF** (`CompressPdfPanel`)

---

## Screenshots

> Add your screenshots in this section.

### Home
![Home Screen](screenshots/home.png)

### Merge
![Merge PDFs](screenshots/merge_pdfs.png)

### Split
![Split PDF](screenshots/split_pdf.png)

### Encrypt
![Encrypt PDF](screenshots/encrypt%20pdf.png)

### Decrypt
![Decrypt PDF](screenshots/decrypt%20pdf.png)

### Rotate Pages
![Rotate Pages](screenshots/rotate%20pages.png)

### Extract Pages
![Extract Pages](screenshots/extract%20pages.png)

### Stamp / Background
![Stamp](screenshots/stamp.png)

### Delete Pages
![Delete Pages](screenshots/delete%20pages.png)

### Reorder Pages
![Reorder Pages](screenshots/reorder.png)

### PDF to Image
![PDF to Image](screenshots/pdf_to_image.png)

### Image to PDF
![Image to PDF](screenshots/image_to_pdf.png)

### Compress PDF
![Compress](screenshots/compress.png)

---

## Notes / Behavior

- Page ranges commonly accept formats like:
  - `1-3`
  - `5`
  - `7-9`
  - `1-3, 5, 7-9`
  - `7-end` (where supported)

---

## License

This project is licensed under the [MIT License](LICENSE).
