package com.smartdocs.invoice.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.Locale;

/**
 * Reads selectable PDF text directly. If the PDF has no usable text,
 * or the upload is an image, it optionally invokes the locally installed
 * Tesseract command-line program. No cloud API or token is used.
 */
@Service
public class DocumentService {
    @Value("${app.ocr.enabled:true}")
    private boolean ocrEnabled;

    @Value("${app.ocr.tesseract-path:tesseract}")
    private String tesseractPath;

    @Value("${app.ocr.language:eng}")
    private String ocrLanguage;

    @Value("${app.upload-dir:./data/uploads}")
    private String uploadDirectory;

    public DocumentReadResult readText(MultipartFile file) throws IOException {
        String originalName = file.getOriginalFilename() == null
                ? "invoice" : Path.of(file.getOriginalFilename()).getFileName().toString();
        String extension = getExtension(originalName);
        Path folder = Paths.get(uploadDirectory).toAbsolutePath().normalize();
        Files.createDirectories(folder);

        // Generate our own file name instead of trusting a name supplied by a user.
        Path savedFile = folder.resolve(System.currentTimeMillis() + "_" +
                java.util.UUID.randomUUID() + "." + extension);
        Files.copy(file.getInputStream(), savedFile, StandardCopyOption.REPLACE_EXISTING);

        String text;
        if ("pdf".equals(extension)) {
            text = extractPdfText(savedFile);
            if (text.isBlank() && ocrEnabled) {
                text = ocrPdf(savedFile);
            }
        } else if ("png".equals(extension) || "jpg".equals(extension)
                || "jpeg".equals(extension) || "tif".equals(extension)
                || "tiff".equals(extension)) {
            text = ocrImage(savedFile);
        } else {
            throw new IllegalArgumentException("Only PDF, PNG, JPG and TIFF files are supported.");
        }

        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException(
                    "No readable text was found. If this is a scan, install Tesseract OCR and try again.");
        }
        return text;
    }

    public String getSavedPathForLatestUpload() {
        // Not used by the extraction logic; the stored path is managed in InvoiceService.
        return uploadDirectory;
    }

    private String extractPdfText(Path path) throws IOException {
        try (PDDocument document = Loader.loadPDF(path.toFile())) {
            return new PDFTextStripper().getText(document);
        }
    }

    private String ocrPdf(Path path) throws IOException {
        StringBuilder result = new StringBuilder();
        try (PDDocument document = Loader.loadPDF(path.toFile())) {
            PDFRenderer renderer = new PDFRenderer(document);
            for (int page = 0; page < document.getNumberOfPages(); page++) {
                BufferedImage image = renderer.renderImageWithDPI(page, 200);
                result.append(runTesseract(image)).append("\n");
            }
        }
        return result.toString();
    }

    private String ocrImage(Path path) throws IOException {
        BufferedImage image = ImageIO.read(path.toFile());
        if (image == null) throw new IllegalArgumentException("The uploaded image could not be opened.");
        return runTesseract(image);
    }

    private String runTesseract(BufferedImage image) throws IOException {
        if (!ocrEnabled) {
            throw new IllegalArgumentException("OCR is disabled. Set app.ocr.enabled=true.");
        }
        Path tempImage = Files.createTempFile("smart-invoice-ocr-", ".png");
        Path tempOutput = Files.createTempFile("smart-invoice-ocr-result-", ".txt");
        try {
            ImageIO.write(image, "png", tempImage.toFile());
            // Tesseract writes result to the output base name plus .txt.
            String outputBase = tempOutput.toString().replaceFirst("\\.txt$", "");
            Process process = new ProcessBuilder(tesseractPath, tempImage.toString(),
                    outputBase, "-l", ocrLanguage).redirectErrorStream(true).start();
            String processOutput;
            try (InputStream input = process.getInputStream()) {
                processOutput = new String(input.readAllBytes());
            }
            int exitCode;
            try {
                exitCode = process.waitFor();
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new IOException("OCR process was interrupted.", ex);
            }
            Path actualOutput = Path.of(outputBase + ".txt");
            if (exitCode != 0 || !Files.exists(actualOutput)) {
                throw new IllegalArgumentException("Tesseract OCR could not run. Install Tesseract and check TESSERACT_PATH. " + processOutput);
            }
            return Files.readString(actualOutput);
        } finally {
            Files.deleteIfExists(tempImage);
            Files.deleteIfExists(tempOutput);
            Files.deleteIfExists(Path.of(tempOutput.toString().replaceFirst("\\.txt$", "") + ".txt"));
        }
    }

    private String getExtension(String name) {
        int dot = name.lastIndexOf('.');
        if (dot < 0) throw new IllegalArgumentException("The uploaded file must have an extension.");
        return name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
