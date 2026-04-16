package com.saksham.pdftool.service;

import com.saksham.pdftool.util.PageRangeUtils;
import org.apache.pdfbox.io.IOUtils;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.multipdf.Overlay;
import org.apache.pdfbox.multipdf.PDFMergerUtility;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.JPEGFactory;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.pdfwriter.compress.CompressParameters;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;

public class PDFService {

    private static final float JPEG_COMPRESSION_QUALITY = 0.85f;

    public boolean merge(File[] files, String outputPath) {
        try {
            for (File file : files) {
                if (file == null || !file.exists()) return false;
            }
            if (files.length == 0) return false;

            PDFMergerUtility merger = new PDFMergerUtility();
            for (File file : files) {
                merger.addSource(file);
            }
            merger.setDestinationFileName(outputPath);
            merger.mergeDocuments(IOUtils.createMemoryOnlyStreamCache());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean splitByRanges(File inputFile, String ranges, File outputDir) {
        if (ranges == null || ranges.trim().isEmpty() || outputDir == null) return false;
        try (PDDocument source = Loader.loadPDF(inputFile)) {
            int totalPages = source.getNumberOfPages();
            int count = 1;
            boolean createdAny = false;

            for (String part : ranges.split(",")) {
                String trimmed = part.trim();
                if (trimmed.isEmpty()) continue;

                SortedSet<Integer> pages = PageRangeUtils.parseRangeSpec(trimmed, totalPages);
                if (pages.isEmpty()) return false;

                try (PDDocument splitDoc = new PDDocument()) {
                    for (int pageNum : pages) {
                        splitDoc.importPage(source.getPage(pageNum - 1));
                    }
                    File outputFile = new File(outputDir, "part_" + count + ".pdf");
                    splitDoc.save(outputFile);
                }

                count++;
                createdAny = true;
            }

            return createdAny;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean encrypt(File inputFile, File outputFile, String password) {
        if (password == null || password.isEmpty()) return false;
        try (PDDocument document = Loader.loadPDF(inputFile)) {
            AccessPermission permissions = new AccessPermission();
            // Use a random owner password so the user password alone cannot unlock owner privileges.
            String ownerPassword = java.util.UUID.randomUUID().toString();
            StandardProtectionPolicy policy = new StandardProtectionPolicy(ownerPassword, password, permissions);
            policy.setEncryptionKeyLength(256);
            document.protect(policy);
            document.save(outputFile);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean decrypt(File inputFile, File outputFile, String password) {
        if (password == null) return false;
        try (PDDocument document = Loader.loadPDF(inputFile, password)) {
            document.setAllSecurityToBeRemoved(true);
            document.save(outputFile);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isPasswordCorrect(File inputFile, String password) {
        if (password == null) return false;
        try (PDDocument ignored = Loader.loadPDF(inputFile, password)) {
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Rotate pages in a PDF.
     *
     * @param inputFile  source PDF
     * @param outputFile destination PDF
     * @param rotation   rotation token: "east" (90° CW), "south" (180°),
     *                   "west" (270° CW / 90° CCW)
     * @param pageRange  comma-separated ranges e.g. "1-3,5,7-9"; empty / null means all pages
     */
    public boolean rotatePages(File inputFile, File outputFile, String rotation, String pageRange) {
        int delta = rotationToDegrees(rotation);
        if (delta < 0) return false;
        try (PDDocument document = Loader.loadPDF(inputFile)) {
            int totalPages = document.getNumberOfPages();
            boolean allPages = pageRange == null || pageRange.trim().isEmpty()
                    || pageRange.trim().equalsIgnoreCase("all");
            SortedSet<Integer> selectedPages = allPages
                    ? null
                    : PageRangeUtils.parseRangeSpec(pageRange, totalPages);
            if (!allPages && selectedPages.isEmpty()) return false;

            for (int i = 1; i <= totalPages; i++) {
                if (allPages || selectedPages.contains(i)) {
                    PDPage page = document.getPage(i - 1);
                    int current = page.getRotation();
                    int next = ((current + delta) % 360 + 360) % 360;
                    page.setRotation(next);
                }
            }
            document.save(outputFile);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Extract specific pages from a PDF into a new PDF.
     *
     * @param inputFile  source PDF
     * @param outputFile destination PDF
     * @param pageRange  comma-separated ranges e.g. "1-3,5,7-9"
     */
    public boolean extractPages(File inputFile, File outputFile, String pageRange) {
        if (pageRange == null || pageRange.trim().isEmpty()) return false;
        try (PDDocument source = Loader.loadPDF(inputFile);
             PDDocument extracted = new PDDocument()) {
            SortedSet<Integer> pages = PageRangeUtils.parseRangeSpec(pageRange, source.getNumberOfPages());
            if (pages.isEmpty()) return false;

            for (int pageNum : pages) {
                extracted.importPage(source.getPage(pageNum - 1));
            }
            extracted.save(outputFile);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Apply a stamp (overlay) or background to every page of a PDF.
     *
     * @param inputFile  source PDF
     * @param stampFile  single-page PDF used as stamp/background
     * @param outputFile destination PDF
     * @param isStamp    {@code true} → stamp (overlay on top);
     *                   {@code false} → background (placed behind)
     */
    public boolean stampOrBackground(File inputFile, File stampFile, File outputFile, boolean isStamp) {
        try (PDDocument input = Loader.loadPDF(inputFile);
             PDDocument stamp = Loader.loadPDF(stampFile);
             Overlay overlay = new Overlay()) {
            if (stamp.getNumberOfPages() < 1) return false;

            overlay.setInputPDF(input);
            overlay.setAllPagesOverlayPDF(stamp);
            overlay.setOverlayPosition(isStamp ? Overlay.Position.FOREGROUND : Overlay.Position.BACKGROUND);

            PDDocument result = overlay.overlayDocuments(Collections.emptyMap());
            try {
                result.save(outputFile);
            } finally {
                if (result != input) {
                    result.close();
                }
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Return the total number of pages in a PDF.
     *
     * @return page count (&ge; 1), or {@code -1} if the file could not be read
     */
    public int getPageCount(File inputFile) {
        try (PDDocument document = Loader.loadPDF(inputFile)) {
            return document.getNumberOfPages();
        } catch (Exception e) {
            return -1;
        }
    }

    /**
     * Delete pages from a PDF.
     *
     * @param inputFile    source PDF
     * @param outputFile   destination PDF
     * @param keptPagesSpec page spec of pages to <em>keep</em>
     *                     (computed by {@link com.saksham.pdftool.util.PageRangeUtils#computeKeptPagesSpec})
     */
    public boolean deletePages(File inputFile, File outputFile, String keptPagesSpec) {
        if (keptPagesSpec == null || keptPagesSpec.trim().isEmpty()) return false;
        try (PDDocument source = Loader.loadPDF(inputFile);
             PDDocument result = new PDDocument()) {
            SortedSet<Integer> pagesToKeep = parseFlexibleRangeSpec(keptPagesSpec, source.getNumberOfPages());
            if (pagesToKeep.isEmpty()) return false;
            for (int pageNum : pagesToKeep) {
                result.importPage(source.getPage(pageNum - 1));
            }
            if (result.getNumberOfPages() == 0) return false;
            result.save(outputFile);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Reorder the pages of a PDF according to an explicit ordered list of page numbers.
     *
     * @param inputFile  source PDF
     * @param outputFile destination PDF
     * @param pageOrder  new page order (1-based); e.g. {@code [3, 1, 2]} outputs pages 3, 1, 2
     */
    public boolean reorderPages(File inputFile, File outputFile, List<Integer> pageOrder) {
        if (pageOrder == null || pageOrder.isEmpty()) return false;
        try (PDDocument source = Loader.loadPDF(inputFile);
             PDDocument reordered = new PDDocument()) {
            int totalPages = source.getNumberOfPages();
            for (int page : pageOrder) {
                if (page < 1 || page > totalPages) return false;
                reordered.importPage(source.getPage(page - 1));
            }
            if (reordered.getNumberOfPages() == 0) return false;
            reordered.save(outputFile);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean pdfToImages(File inputPdf, File outputDir, String format, int dpi) {
        if (inputPdf == null || outputDir == null) return false;
        String ext = "png".equalsIgnoreCase(format) ? "png" : "jpg";
        int safeDpi = Math.max(72, dpi);

        if (!outputDir.exists() && !outputDir.mkdirs()) return false;

        String fileName = inputPdf.getName();
        int dot = fileName.lastIndexOf('.');
        String baseName = dot > 0 ? fileName.substring(0, dot) : fileName;

        try (PDDocument document = Loader.loadPDF(inputPdf)) {
            PDFRenderer renderer = new PDFRenderer(document);
            int pages = document.getNumberOfPages();
            for (int i = 0; i < pages; i++) {
                BufferedImage image = renderer.renderImageWithDPI(i, safeDpi, ImageType.RGB);
                File outputImage = new File(outputDir,
                        String.format("%s_page_%03d.%s", baseName, i + 1, ext));
                if (!ImageIO.write(image, ext, outputImage)) {
                    return false;
                }
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean imagesToPdf(File[] imageFiles, File outputPdf) {
        if (imageFiles == null || imageFiles.length == 0 || outputPdf == null) return false;
        try (PDDocument document = new PDDocument()) {
            for (File imageFile : imageFiles) {
                BufferedImage image = ImageIO.read(imageFile);
                if (image == null) return false;

                PDRectangle pageRect = image.getWidth() >= image.getHeight()
                        ? new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth())
                        : PDRectangle.A4;
                PDPage page = new PDPage(pageRect);
                document.addPage(page);

                String lowerName = imageFile.getName().toLowerCase(Locale.ROOT);
                PDImageXObject imageObject = (lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg"))
                        ? JPEGFactory.createFromImage(document, image, JPEG_COMPRESSION_QUALITY)
                        : LosslessFactory.createFromImage(document, image);

                try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
                    float pageW = pageRect.getWidth();
                    float pageH = pageRect.getHeight();
                    float imgW = image.getWidth();
                    float imgH = image.getHeight();
                    float scale = Math.min(pageW / imgW, pageH / imgH);
                    float drawW = imgW * scale;
                    float drawH = imgH * scale;
                    float x = (pageW - drawW) / 2f;
                    float y = (pageH - drawH) / 2f;
                    contentStream.drawImage(imageObject, x, y, drawW, drawH);
                }
            }
            document.save(outputPdf);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean compressPdf(File inputPdf, File outputPdf) {
        if (inputPdf == null || outputPdf == null) return false;
        try (PDDocument document = Loader.loadPDF(inputPdf)) {
            document.setAllSecurityToBeRemoved(true);
            document.save(outputPdf, CompressParameters.DEFAULT_COMPRESSION);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static int rotationToDegrees(String rotation) {
        if (rotation == null) return -1;
        String normalized = rotation.trim().toLowerCase(Locale.ROOT);
        int fromToken = switch (normalized) {
            case "east" -> 90;
            case "south" -> 180;
            case "west" -> 270;
            default -> -1;
        };
        if (fromToken >= 0) return fromToken;

        String numeric = normalized
                .replace("degrees", "")
                .replace("degree", "")
                .replace("deg", "")
                .replace("°", "")
                .trim();
        try {
            int value = Integer.parseInt(numeric);
            // Normalize to [0, 359], preserving equivalent positive rotation for negatives.
            int normalizedDegrees = ((value % 360) + 360) % 360;
            return switch (normalizedDegrees) {
                case 0, 90, 180, 270 -> normalizedDegrees;
                default -> -1;
            };
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static SortedSet<Integer> parseFlexibleRangeSpec(String spec, int totalPages) {
        String normalized = spec.replaceAll("\\s+", ",");
        return PageRangeUtils.parseRangeSpec(normalized, totalPages);
    }
}
