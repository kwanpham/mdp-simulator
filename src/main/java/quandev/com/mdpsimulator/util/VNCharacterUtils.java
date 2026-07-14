package js.technology.sgbibft2commonlibrary.util;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.text.Normalizer;
import java.util.regex.Pattern;

@Slf4j
public class VNCharacterUtils {

    private static final Pattern DIACRITICS = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
    private static final Pattern MULTI_SPACE = Pattern.compile("\\s+");

    /**
     * Loại bỏ dấu tiếng Việt + chuẩn hóa text:
     * - Xóa dấu tổ hợp & dựng sẵn
     * - Thay thế Đ/đ
     * - Chuẩn hóa khoảng trắng (NO-BREAK SPACE, tab, nhiều space → 1 space)
     * - Thay thế gạch nối đặc biệt (–, — → -)
     */
    public static String removeAccent(String s) {
        if (StringUtils.isBlank(s)) return "";

        // Normalize để tách ký tự tổ hợp (A + ◌̣)
        String temp = Normalizer.normalize(s, Normalizer.Form.NFD);

        // Xóa dấu
        temp = DIACRITICS.matcher(temp).replaceAll("");

        // Thay thế Đ/đ
        temp = temp.replace("Đ", "D").replace("đ", "d");

        // Chuẩn hóa khoảng trắng
        temp = temp.replace('\u00A0', ' '); // NO-BREAK SPACE → space
        temp = MULTI_SPACE.matcher(temp).replaceAll(" ").trim();

        // Chuẩn hóa gạch nối đặc biệt
        temp = temp.replace("–", "-").replace("—", "-");

        return temp;
    }

    public static void main(String[] args) {
        System.out.println(VNCharacterUtils.removeAccent("LÝ THỊ OANH THỦY"));
    }
}