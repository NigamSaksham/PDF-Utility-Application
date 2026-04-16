package com.saksham.pdftool.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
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

public class PDFtkService {

    private static final float JPEG_COMPRESSION_QUALITY = 0.85f;

    public boolean merge(File[] files, String outputPath) {
        try {
            List<String> command = new ArrayList<>();
            command.add("pdftk");

            for (File file : files) {
                command.add(file.getAbsolutePath());
            }

            command.add("cat");
            command.add("output");
            command.add(outputPath);

            return runCommand(command);

        } catch (Exception e) {
            return false;
        }
    }

    public boolean splitByRanges(File inputFile, String ranges, File outputDir) {
        try {
            String[] parts = ranges.split(",");
            int count = 1;

            for (String part : parts) {
                String outputPath = new File(outputDir,
                        "part_" + count + ".pdf").getAbsolutePath();

                List<String> command = Arrays.asList(
                        "pdftk",
                        inputFile.getAbsolutePath(),
                        "cat",
                        part.trim(),
                        "output",
                        outputPath
                );

                if (!runCommand(command)) return false;

                count++;
            }

            return true;

        } catch (Exception e) {
            return false;
        }
    }

    public boolean encrypt(File inputFile, File outputFile, String password) {
        List<String> command = Arrays.asList(
                "pdftk",
                inputFile.getAbsolutePath(),
                "output",
                outputFile.getAbsolutePath(),
                "user_pw",
                password
        );

        return runCommand(command);
    }

    public boolean decrypt(File inputFile, File outputFile, String password) {
        List<String> command = Arrays.asList(
                "pdftk",
                inputFile.getAbsolutePath(),
                "input_pw",
                password,
                "output",
                outputFile.getAbsolutePath()
        );

        return runCommand(command);
    }

    public boolean isPasswordCorrect(File inputFile, String password) {
        List<String> command = Arrays.asList(
                "pdftk",
                inputFile.getAbsolutePath(),
                "input_pw",
                password,
                "dump_data"
        );

        return runCommand(command);
    }

    /**
     * Rotate pages in a PDF.
     *
     * @param inputFile  source PDF
     * @param outputFile destination PDF
     * @param rotation   pdftk rotation token: "east" (90° CW), "south" (180°),
     *                   "west" (270° CW / 90° CCW)
     * @param pageRange  comma-separated ranges e.g. "1-3,5,7-9"; empty / null means all pages
     */
    public boolean rotatePages(File inputFile, File outputFile, String rotation, String pageRange) {
        try {
            List<String> command = new ArrayList<>();
            command.add("pdftk");
            command.add(inputFile.getAbsolutePath());
            command.add("cat");

            boolean allPages = pageRange == null || pageRange.trim().isEmpty()
                    || pageRange.trim().equalsIgnoreCase("all");

            if (allPages) {
                command.add("1-end" + rotation);
            } else {
                for (String part : pageRange.split(",")) {
                    String trimmed = part.trim();
                    if (!trimmed.isEmpty()) {
                        command.add(trimmed + rotation);
                    }
                }
            }

            command.add("output");
            command.add(outputFile.getAbsolutePath());

            return runCommand(command);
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
        try {
            List<String> command = new ArrayList<>();
            command.add("pdftk");
            command.add(inputFile.getAbsolutePath());
            command.add("cat");

            for (String part : pageRange.split(",")) {
                String trimmed = part.trim();
                if (!trimmed.isEmpty()) {
                    command.add(trimmed);
                }
            }

            command.add("output");
            command.add(outputFile.getAbsolutePath());

            return runCommand(command);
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
        List<String> command = Arrays.asList(
                "pdftk",
                inputFile.getAbsolutePath(),
                isStamp ? "stamp" : "background",
                stampFile.getAbsolutePath(),
                "output",
                outputFile.getAbsolutePath()
        );

        return runCommand(command);
    }

    /**
     * Return the total number of pages in a PDF by parsing {@code pdftk … dump_data} output.
     *
     * @return page count (&ge; 1), or {@code -1} if pdftk failed or the value could not be parsed
     */
    public int getPageCount(File inputFile) {
        try {
            List<String> command = Arrays.asList("pdftk", inputFile.getAbsolutePath(), "dump_data");
            ProcessBuilder pb = new ProcessBuilder(command);
            pb.redirectErrorStream(true);
            Process process = pb.start();

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("NumberOfPages:")) {
                        String[] parts = line.split(":", 2);
                        if (parts.length == 2) {
                            try {
                                return Integer.parseInt(parts[1].trim());
                            } catch (NumberFormatException nfe) {
                                return -1;
                            }
                        }
                    }
                }
            }
            process.waitFor();
            return -1;
        } catch (Exception e) {
            return -1;
        }
    }

    /**
     * Delete pages from a PDF.
     *
     * @param inputFile    source PDF
     * @param outputFile   destination PDF
     * @param keptPagesSpec pdftk {@code cat} spec of pages to <em>keep</em>
     *                     (computed by {@link com.saksham.pdftool.util.PageRangeUtils#computeKeptPagesSpec})
     */
    public boolean deletePages(File inputFile, File outputFile, String keptPagesSpec) {
        try {
            List<String> command = new ArrayList<>();
            command.add("pdftk");
            command.add(inputFile.getAbsolutePath());
            command.add("cat");
            for (String token : keptPagesSpec.split("\\s+")) {
                if (!token.isEmpty()) command.add(token);
            }
            command.add("output");
            command.add(outputFile.getAbsolutePath());
            return runCommand(command);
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
        try {
            List<String> command = new ArrayList<>();
            command.add("pdftk");
            command.add(inputFile.getAbsolutePath());
            command.add("cat");
            for (int page : pageOrder) {
                command.add(String.valueOf(page));
            }
            command.add("output");
            command.add(outputFile.getAbsolutePath());
            return runCommand(command);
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

    // ------------------------------------------------------------------ core executor
    private boolean runCommand(List<String> command) {
        try {
            ProcessBuilder pb = new ProcessBuilder(command);
            pb.redirectErrorStream(true);

            Process process = pb.start();

            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream())
            );

            while (reader.readLine() != null) {
                // Optional: print logs
            }

            return process.waitFor() == 0;

        } catch (Exception e) {
            return false;
        }
    }
}
