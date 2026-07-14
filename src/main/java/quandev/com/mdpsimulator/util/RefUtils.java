package quandev.com.mdpsimulator.util;

import io.hypersistence.tsid.TSID;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class RefUtils {

    private static final String CHARS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter TIMESTAMP_FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    /**
     * Hàm dùng chung để tạo ID theo cấu trúc PSS: 4 + 8 + 17 + 6 = 35 ký tự
     *
     * @param prefix 4 ký tự (Mã dịch vụ hoặc Mã thông điệp)
     * @param bic    8 ký tự (Mã BIC của tổ chức gửi)
     * @param suffix 6 ký tự (Chuỗi ngẫu nhiên hoặc mã tham chiếu nội bộ)
     * @return Chuỗi ID định dạng 35 ký tự
     */
    private static String generateBaseId(String prefix, String bic, String suffix) {
        String timestamp = LocalDateTime.now().format(TIMESTAMP_FORMATTER);
        return prefix + bic + timestamp + suffix;
    }

    /**
     * Sinh chuỗi ngẫu nhiên 6 ký tự (số và chữ in hoa)
     */
    private static String generateRandomSuffix() {
        StringBuilder sb = new StringBuilder(6);
        for (int i = 0; i < 6; i++) {
            sb.append(CHARS.charAt(RANDOM.nextInt(CHARS.length())));
        }
        return sb.toString();
    }

    /**
     * 1. Gen bizMsgIdr: Định danh duy nhất cho luồng nghiệp vụ
     * Cấu trúc: [Mã dịch vụ-4][Mã BIC-8][Timestamp-17][Chuỗi random-6] [1]
     */
    public static String generateBizMsgIdr(String serviceCode, String senderBic) {
        // serviceCode: 0100 (Inquiry), 0200 (Transfer), 0300 (Refund)... [1]
        return generateBaseId(serviceCode, senderBic, generateRandomSuffix());
    }

    /**
     * 2. Gen msgId: Định danh duy nhất cho bản tin (pacs.008, camt.003...)
     * Cấu trúc: [Mã thông điệp-4][Mã BIC-8][Timestamp-17][Chuỗi random-6] [2]
     */
    public static String generateMsgId(String msgTypePrefix, String senderBic) {
        // msgTypePrefix: CA03, PA08, PA02... [4]
        return generateBaseId(msgTypePrefix, senderBic, generateRandomSuffix());
    }

    /**
     * 3. Gen txId: Định danh duy nhất cho 1 giao dịch của TCTV
     * Cấu trúc: [Mã dịch vụ-4][Mã BIC-8][Timestamp-17][Reference-6] [3]
     */
    public static String generateTxId(String serviceCode, String senderBic, String internalRef) {
        // internalRef: Mã tham chiếu nội bộ 6 ký tự của ngân hàng [5]
        // Nếu không có mã tham chiếu cụ thể, có thể dùng chuỗi ngẫu nhiên
        String suffix = (internalRef != null && internalRef.length() == 6)
                ? internalRef.toUpperCase()
                : generateRandomSuffix();
        return generateBaseId(serviceCode, senderBic, suffix);
    }


    //uuid v7 utc time
    public static String generateRequestId() {
        return generateUUIDv7String();
    }

    public static UUID generateUUIDv7() {
        long unixMillis = System.currentTimeMillis(); // UTC / GMT+0

        // 48-bit timestamp
        long time = unixMillis & 0xFFFFFFFFFFFFL;

        ThreadLocalRandom rnd = ThreadLocalRandom.current();

        /*
         * MSB:
         * 48 bits timestamp
         * 4 bits version (7)
         * 12 bits random
         */
        long msb =
                (time << 16)
                        | (0x7L << 12)
                        | rnd.nextInt() & 0xFFFL;

        /*
         * LSB:
         * 2 bits variant (10)
         * 62 bits random
         */
        long lsb =
                (rnd.nextLong() & 0x3FFFFFFFFFFFFFFFL)
                        | 0x8000000000000000L;

        return new UUID(msb, lsb);
    }

    public static String generateUUIDv7String() {
        return generateUUIDv7().toString();
    }

    public static long generateTsid() {
        return TSID.Factory.getTsid().toLong();
    }

    private static final TSID.Factory FACTORY = TSID.Factory.builder()
            .withNode(0) // single node
            .build();

    public static long nextTsId() {
        return FACTORY.generate().toLong();
    }

    public static String nextTsIdStr() {
        return FACTORY.generate().toString(); // base32 string
    }
}

