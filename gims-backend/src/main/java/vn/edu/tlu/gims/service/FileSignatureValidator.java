package vn.edu.tlu.gims.service;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import vn.edu.tlu.gims.exception.BusinessException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Component
public class FileSignatureValidator {

    private static final int HEADER_SAMPLE_SIZE = 512;

    /**
     * Kiểm tra Magic Bytes đầu tệp để ngăn tệp thực thi / script giả mạo phần mở rộng (VD: .exe đổi thành .pdf).
     */
    public void validate(MultipartFile file, String extension) {
        byte[] header;
        int len;
        try (InputStream is = file.getInputStream()) {
            byte[] buf = new byte[HEADER_SAMPLE_SIZE];
            len = is.readNBytes(buf, 0, HEADER_SAMPLE_SIZE);
            header = buf;
        } catch (IOException ex) {
            throw new BusinessException("Không thể đọc nội dung tệp tải lên để kiểm tra an toàn");
        }

        if (len <= 0) {
            throw new BusinessException("Tệp tải lên rỗng hoặc không hợp lệ");
        }

        if (isDangerousExecutableOrScript(header, len)) {
            throw new BusinessException("Phát hiện tệp thực thi hoặc mã kịch bản không an toàn — hệ thống từ chối tải lên");
        }

        boolean matches = switch (extension.toLowerCase(Locale.ROOT)) {
            case "pdf" -> startsWith(header, len, 0x25, 0x50, 0x44, 0x46, 0x2D); // %PDF-
            case "png" -> startsWith(header, len, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A);
            case "jpg", "jpeg" -> startsWith(header, len, 0xFF, 0xD8, 0xFF);
            case "zip", "docx", "xlsx", "pptx" ->
                    startsWith(header, len, 0x50, 0x4B, 0x03, 0x04)
                            || startsWith(header, len, 0x50, 0x4B, 0x05, 0x06)
                            || startsWith(header, len, 0x50, 0x4B, 0x07, 0x08);
            case "doc", "xls", "ppt" ->
                    startsWith(header, len, 0xD0, 0xCF, 0x11, 0xE0, 0xA1, 0xB1, 0x1A, 0xE1);
            case "rar" -> startsWith(header, len, 0x52, 0x61, 0x72, 0x21, 0x1A, 0x07); // Rar!\x1A\x07
            case "dwg" -> startsWith(header, len, 0x41, 0x43, 0x31, 0x30); // AC10 (AutoCAD DWG)
            case "txt", "csv" -> isPlainText(header, len);
            default -> false;
        };

        if (!matches) {
            throw new BusinessException("Nội dung tệp không khớp với định dạng ." + extension
                    + " (vui lòng tải đúng tệp gốc, không đổi đuôi tệp khác)");
        }
    }

    private boolean isDangerousExecutableOrScript(byte[] buf, int len) {
        // Windows PE/EXE/DLL: "MZ"
        if (startsWith(buf, len, 0x4D, 0x5A)) return true;
        // Linux ELF
        if (startsWith(buf, len, 0x7F, 0x45, 0x4C, 0x46)) return true;
        // Java Class / Mach-O
        if (startsWith(buf, len, 0xCA, 0xFE, 0xBA, 0xBE)
                || startsWith(buf, len, 0xFE, 0xED, 0xFA, 0xCE)
                || startsWith(buf, len, 0xFE, 0xED, 0xFA, 0xCF)
                || startsWith(buf, len, 0xCE, 0xFA, 0xED, 0xFE)
                || startsWith(buf, len, 0xCF, 0xFA, 0xED, 0xFE)) {
            return true;
        }
        // Shebang script (#!)
        if (startsWith(buf, len, 0x23, 0x21)) return true;

        String textPrefix = new String(buf, 0, Math.min(len, 128), StandardCharsets.UTF_8)
                .trim()
                .toLowerCase(Locale.ROOT);
        return textPrefix.startsWith("<!doctype html")
                || textPrefix.startsWith("<html")
                || textPrefix.startsWith("<script")
                || textPrefix.startsWith("<?php");
    }

    private boolean isPlainText(byte[] buf, int len) {
        for (int i = 0; i < len; i++) {
            if (buf[i] == 0x00) {
                return false;
            }
        }
        return true;
    }

    private boolean startsWith(byte[] buf, int len, int... magic) {
        if (len < magic.length) return false;
        for (int i = 0; i < magic.length; i++) {
            if ((buf[i] & 0xFF) != magic[i]) {
                return false;
            }
        }
        return true;
    }
}
