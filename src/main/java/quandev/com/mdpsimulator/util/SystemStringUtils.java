package js.technology.sgbibft2commonlibrary.util;

import lombok.experimental.UtilityClass;
import org.slf4j.helpers.FormattingTuple;
import org.slf4j.helpers.MessageFormatter;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

@UtilityClass
public class SystemStringUtils {


    public static String stringFormat(String format, String... params) {
        FormattingTuple ft = MessageFormatter.arrayFormat(format, params);
        return ft.getMessage();
    }

    public static String maskMiddle(String field) {
        int length = field.length();

        if (length <= 10) {
            // If the length is ≤ 10, mask everything except the first and last character
            if (length <= 2) return field; // If too short, return as is

            String start = field.substring(0, 1); // Keep first character
            String end = field.substring(length - 1); // Keep last character
            String middle = "_".repeat(length - 2); // Mask the middle part

            return start + middle + end;
        }

        // Default masking for length > 10 (First 6 and Last 4 visible)
        String start = field.substring(0, 6);
        String end = field.substring(length - 4);
        String middle = "_".repeat(length - 10);

        return start + middle + end;
    }

    private static final char[] HEX_ARRAY = "0123456789ABCDEF".toCharArray();

    public static String bytesToHex(byte[] bytes) {
        char[] hexChars = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int v = bytes[i] & 0xFF;
            hexChars[i * 2] = HEX_ARRAY[v >>> 4];
            hexChars[i * 2 + 1] = HEX_ARRAY[v & 0x0F];
        }
        return new String(hexChars);
    }

    public static byte[] hexToBytes(String hex) {
        // Remove any spaces and ensure uppercase for consistency
        hex = hex.replaceAll("\\s", "").toUpperCase();

        // Check if the hex string length is valid (must be even)
        if (hex.length() % 2 != 0) {
            throw new IllegalArgumentException("Invalid hex string length");
        }

        byte[] bytes = new byte[hex.length() / 2];

        for (int i = 0; i < hex.length(); i += 2) {
            // Get two characters representing one byte
            char highNibble = hex.charAt(i);
            char lowNibble = hex.charAt(i + 1);

            // Convert hex chars to their byte value
            int high = indexOfHexChar(highNibble);
            int low = indexOfHexChar(lowNibble);

            if (high == -1 || low == -1) {
                throw new IllegalArgumentException("Invalid hex character");
            }

            // Combine the nibbles into a byte
            bytes[i / 2] = (byte) ((high << 4) | low);
        }

        return bytes;
    }

    private static int indexOfHexChar(char c) {
        for (int i = 0; i < HEX_ARRAY.length; i++) {
            if (HEX_ARRAY[i] == c) {
                return i;
            }
        }
        return -1;
    }


    public static String decompressGzipBase64String(String compressedBase64String) throws IOException {
        byte[] compressedBytes = Base64.getDecoder().decode(compressedBase64String);

        try (ByteArrayInputStream byteArrayInputStream = new ByteArrayInputStream(compressedBytes);
             GZIPInputStream gzipInputStream = new GZIPInputStream(byteArrayInputStream);
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {

            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = gzipInputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }
            return outputStream.toString(StandardCharsets.UTF_8); // Use the correct encoding
        }
    }

    public static String compressToBase64(String text) throws Exception {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             GZIPOutputStream gzip = new GZIPOutputStream(baos)) {

            gzip.write(text.getBytes(StandardCharsets.UTF_8));
            // gzip.close() sẽ tự gọi khi try-with-resources kết thúc
            gzip.finish();
            byte[] compressedBytes = baos.toByteArray();
            return Base64.getEncoder().encodeToString(compressedBytes);
        }
    }

    public static String sanitizeInput(String input) {
        if (input == null) return "";
        return input.replaceAll("[<>\"']", ""); // Loại bỏ ký tự nguy hiểm
    }
}
