package com.saksham.pdftool.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class PDFServiceTest {

    private final PDFService service = new PDFService();

    @TempDir
    Path tempDir;

    @Test
    void splitByRangesSupportsEndToken() throws IOException {
        File input = createPdf(tempDir.resolve("source.pdf"), 5);
        File outDir = tempDir.resolve("split").toFile();
        assertTrue(outDir.mkdirs());

        boolean success = service.splitByRanges(input, "1-2,4-end", outDir);

        assertTrue(success);
        try (PDDocument part1 = Loader.loadPDF(new File(outDir, "part_1.pdf"));
             PDDocument part2 = Loader.loadPDF(new File(outDir, "part_2.pdf"))) {
            assertEquals(2, part1.getNumberOfPages());
            assertEquals(2, part2.getNumberOfPages());
        }
    }

    @Test
    void rotatePagesAcceptsNumericDegrees() throws IOException {
        File input = createPdf(tempDir.resolve("rotate-in.pdf"), 1);
        File output = tempDir.resolve("rotate-out.pdf").toFile();

        boolean success = service.rotatePages(input, output, "90", "");

        assertTrue(success);
        try (PDDocument rotated = Loader.loadPDF(output)) {
            assertEquals(90, rotated.getPage(0).getRotation());
        }
    }

    @Test
    void encryptThenValidateAndDecrypt() throws IOException {
        File input = createPdf(tempDir.resolve("plain.pdf"), 1);
        File encrypted = tempDir.resolve("encrypted.pdf").toFile();
        File decrypted = tempDir.resolve("decrypted.pdf").toFile();

        assertTrue(service.encrypt(input, encrypted, "secret"));
        assertTrue(service.isPasswordCorrect(encrypted, "secret"));
        assertFalse(service.isPasswordCorrect(encrypted, "wrong"));
        assertTrue(service.decrypt(encrypted, decrypted, "secret"));

        try (PDDocument plain = Loader.loadPDF(decrypted)) {
            assertEquals(1, plain.getNumberOfPages());
            assertFalse(plain.isEncrypted());
        }
    }

    private static File createPdf(Path path, int pages) throws IOException {
        try (PDDocument document = new PDDocument()) {
            for (int i = 0; i < pages; i++) {
                document.addPage(new PDPage());
            }
            document.save(path.toFile());
        }
        return path.toFile();
    }
}
