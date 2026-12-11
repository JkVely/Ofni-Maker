package com.ofni.util;

import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

public final class ImageUploadValidator {

    private static final long MAX_BYTES = 10L * 1024 * 1024;

    private ImageUploadValidator() {
    }

    public static void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La imagen es requerida.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE,
                "La imagen supera el tamaño máximo permitido de 10 MB.");
        }
        byte[] header = readHeader(file);
        if (!isJpeg(header) && !isPng(header) && !isWebp(header)) {
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "Formato de imagen no permitido. Solo se aceptan JPG, PNG o WEBP.");
        }
    }

    private static byte[] readHeader(MultipartFile file) {
        try {
            byte[] bytes = file.getBytes();
            int len = Math.min(bytes.length, 12);
            byte[] header = new byte[len];
            System.arraycopy(bytes, 0, header, 0, len);
            return header;
        } catch (java.io.IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "No se pudo leer la imagen subida.");
        }
    }

    private static boolean isJpeg(byte[] h) {
        return h.length >= 3
            && (h[0] & 0xFF) == 0xFF
            && (h[1] & 0xFF) == 0xD8
            && (h[2] & 0xFF) == 0xFF;
    }

    private static boolean isPng(byte[] h) {
        return h.length >= 8
            && (h[0] & 0xFF) == 0x89
            && h[1] == 0x50 && h[2] == 0x4E && h[3] == 0x47
            && h[4] == 0x0D && h[5] == 0x0A && h[6] == 0x1A && h[7] == 0x0A;
    }

    private static boolean isWebp(byte[] h) {
        return h.length >= 12
            && h[0] == 0x52 && h[1] == 0x49 && h[2] == 0x46 && h[3] == 0x46
            && h[8] == 0x57 && h[9] == 0x45 && h[10] == 0x42 && h[11] == 0x50;
    }
}
