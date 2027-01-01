package com.mediexplain.backend.service;

import com.mediexplain.backend.enums.ExtractionMethod;
import com.mediexplain.backend.exception.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class DocumentExtractor {
    @Value("${mediexplain.tesseract:tesseract}")
    private String executable;

    public record Page(String text, ExtractionMethod method) {}

    public String validate(byte[] data) {
        if (data.length == 0) throw new InvalidFileException();
        if (data.length > 10 * 1024 * 1024) throw new FileTooLargeException();
        try {
            if (new String(data, 0, Math.min(5, data.length), StandardCharsets.US_ASCII).equals("%PDF-")) {
                try (var pdf = Loader.loadPDF(data)) {
                    if (pdf.isEncrypted() || pdf.getNumberOfPages() < 1 || pdf.getNumberOfPages() > 10)
                        throw new InvalidFileException();
                    for (var page : pdf.getPages()) {
                        var box = page.getCropBox();
                        checkSize((int)(box.getWidth()*2), (int)(box.getHeight()*2));
                    }
                    return "application/pdf";
                }
            }
            try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(data))) {
                var readers = ImageIO.getImageReaders(input);
                if (!readers.hasNext()) throw new UnsupportedFileTypeException();
                var reader = readers.next();
                try {
                    var type = switch (reader.getFormatName().toLowerCase(Locale.ROOT)) {
                        case "png" -> "image/png";
                        case "jpeg" -> "image/jpeg";
                        default -> throw new UnsupportedFileTypeException();
                    };
                    reader.setInput(input);
                    checkSize(reader.getWidth(0), reader.getHeight(0));
                    reader.read(0).flush();
                    return type;
                } finally { reader.dispose(); }
            }
        } catch (IOException | IllegalArgumentException e) { throw new InvalidFileException(e); }
    }

    private void checkSize(int w, int h) {
        if (w < 1 || h < 1 || w > 8000 || h > 8000 || (long) w*h > 16000000)
            throw new InvalidFileException();
    }

    public List<Page> extract(byte[] data, String mime) throws IOException {
        if (!mime.equals("application/pdf")) return List.of(new Page(ocr(data), ExtractionMethod.OCR));
        var pages = new ArrayList<Page>();
        try (PDDocument pdf = Loader.loadPDF(data)) {
            var renderer = new PDFRenderer(pdf);
            for (int i=0; i<pdf.getNumberOfPages(); i++) {
                var stripper = new PDFTextStripper();
                stripper.setSortByPosition(true);
                stripper.setStartPage(i+1);
                stripper.setEndPage(i+1);
                String text = stripper.getText(pdf);
                if (text.isBlank()) {
                    BufferedImage image = renderer.renderImage(i, 2);
                    var out = new ByteArrayOutputStream();
                    ImageIO.write(image, "png", out);
                    image.flush();
                    pages.add(new Page(ocr(out.toByteArray()), ExtractionMethod.OCR));
                } else {
                    if (text.length() > 100000) throw new InvalidFileException();
                    pages.add(new Page(text, ExtractionMethod.PDF_TEXT));
                }
            }
        }
        return pages;
    }

    private String ocr(byte[] image) throws IOException {
        var process = new ProcessBuilder(executable, "stdin", "stdout", "-l", "eng")
                .redirectError(ProcessBuilder.Redirect.DISCARD).start();
        try (var threads = Executors.newVirtualThreadPerTaskExecutor()) {
            try {
                var output = threads.submit(() -> process.getInputStream().readNBytes(100001));
                var input = threads.submit(() -> {
                    try (var stream = process.getOutputStream()) { stream.write(image); }
                    return true;
                });
                if (!process.waitFor(30, TimeUnit.SECONDS) || process.exitValue() != 0)
                    throw new IOException("OCR failed");
                input.get();
                var bytes = output.get();
                if (bytes.length > 100000) throw new InvalidFileException();
                return new String(bytes, StandardCharsets.UTF_8);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException(e);
            } catch (ExecutionException e) { throw new IOException(e); }
            finally { process.destroyForcibly(); }
        }
    }
}
