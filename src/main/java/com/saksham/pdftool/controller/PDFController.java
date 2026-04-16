package com.saksham.pdftool.controller;

import com.saksham.pdftool.service.PDFService;

import java.io.File;
import java.util.List;

public class PDFController {

    private PDFService service = new PDFService();

    public boolean merge(File[] files, String outputPath) {
        return service.merge(files, outputPath);
    }

    public boolean split(File file, String ranges, File outputDir) {
        return service.splitByRanges(file, ranges, outputDir);
    }

    public boolean encrypt(File input, File output, String password) {
        return service.encrypt(input, output, password);
    }

    public boolean decrypt(File input, File output, String password) {
        return service.decrypt(input, output, password);
    }

    public boolean validatePassword(File file, String password) {
        return service.isPasswordCorrect(file, password);
    }

    public boolean rotatePages(File input, File output, String rotation, String pageRange) {
        return service.rotatePages(input, output, rotation, pageRange);
    }

    public boolean extractPages(File input, File output, String pageRange) {
        return service.extractPages(input, output, pageRange);
    }

    public boolean stampOrBackground(File input, File stampFile, File output, boolean isStamp) {
        return service.stampOrBackground(input, stampFile, output, isStamp);
    }

    public int getPageCount(File file) {
        return service.getPageCount(file);
    }

    public boolean deletePages(File input, File output, String keptPagesSpec) {
        return service.deletePages(input, output, keptPagesSpec);
    }

    public boolean reorderPages(File input, File output, List<Integer> pageOrder) {
        return service.reorderPages(input, output, pageOrder);
    }

    public boolean pdfToImages(File inputPdf, File outputDir, String format, int dpi) {
        return service.pdfToImages(inputPdf, outputDir, format, dpi);
    }

    public boolean imagesToPdf(File[] imageFiles, File outputPdf) {
        return service.imagesToPdf(imageFiles, outputPdf);
    }

    public boolean compressPdf(File inputPdf, File outputPdf) {
        return service.compressPdf(inputPdf, outputPdf);
    }
}
