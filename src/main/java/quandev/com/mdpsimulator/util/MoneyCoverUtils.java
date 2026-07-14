package js.technology.sgbibft2commonlibrary.util;

import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;

import java.math.BigDecimal;

@UtilityClass
public class MoneyCoverUtils {


    public static String formatExchangeRateToIbft(BigDecimal input) {
        // Xóa dấu thập phân, lấy chuỗi số
        String plain = input.stripTrailingZeros().toPlainString(); // e.g. 0.1212345

        // Tách phần nguyên và thập phân
        int indexDot = plain.indexOf(".");
        String integerPart = (indexDot >= 0) ? plain.substring(0, indexDot) : plain;
        String decimalPart = (indexDot >= 0) ? plain.substring(indexDot + 1) : "";

        String digitsOnly = integerPart + decimalPart;

        // Tính vị trí dấu thập phân (1-based), tính từ trái sang
        int decimalPos = decimalPart.length(); // +1 vì vị trí bắt đầu sau chữ số cuối của phần nguyên

        // Loại bỏ các chữ số 0 ở đầu (ví dụ phần nguyên là "0")
        digitsOnly = digitsOnly.replaceFirst("^0+(?!$)", "");

        // Nếu ít hơn 7 chữ số, thêm số 0 phía sau (căn phải)
        String padded = StringUtils.rightPad(digitsOnly, 7, '0');

        // Lấy đúng 7 chữ số
        String numberPart = padded.substring(0, 7);

        return decimalPos + numberPart;
    }


    public static String coverCoreAmountToIbftAmount(Long amount) {
        return StringUtils.leftPad(amount.toString() + "00", 12, "0");
    }


    public static long coverIbftAmountToCoreAmount(String ibftAmount) {
        return Long.parseLong(StringUtils.left(ibftAmount, ibftAmount.length() - 2));
    }

    public static String coverIbftAmountToStringAmount(String ibftAmount) {
        return Long.valueOf(StringUtils.left(ibftAmount, ibftAmount.length() - 2)).toString();
    }


    public static String coverISO20022AmountToISO8583AmountVND(String iso20022Amount) {
        String tempAmount;
        if (iso20022Amount.indexOf(".") > 0) {
            tempAmount = iso20022Amount.substring(0, iso20022Amount.indexOf("."));
        } else
            tempAmount = iso20022Amount;

        return StringUtils.leftPad(Long.parseLong(tempAmount) + "00", 12, '0');
    }


    /**
     * Parse an ISO8583 DE#4 transaction amount into a simple numeric value.
     * Example: "000000123400" -> 1234
     *
     * @param de04 the DE#4 transaction amount (validated by @RequireDe04)
     * @return parsed amount as BigDecimal
     */
    public static BigDecimal pureAmount(String de04) {
        // Ensure not null
        if (de04 == null) {
            throw new IllegalArgumentException("DE#4 cannot be null");
        }

        // Remove leading zeros
        String normalized = de04.replaceFirst("^0+(?!$)", "");

        // DE#4 is usually represented in "minor units" (last two digits = cents)
        // Example: "000000123400" -> "123400" -> 1234.00
        if (normalized.length() <= 2) {
            // Pad with leading zeros if too short
            normalized = String.format("%03d", Integer.parseInt(normalized));
        }

        int scale = 2; // 2 decimal places = cents
        BigDecimal amount = new BigDecimal(normalized)
                .movePointLeft(scale);

        return amount.stripTrailingZeros();
    }

    public static final String BIGDECIMAL_PATTERN = "^[+-]?(?:\\d+(?:\\.\\d+)?|\\.\\d+)(?:[eE][+-]?\\d+)?$";

    public static BigDecimal stringToBigDecimalSafe(String value) {
        if (StringUtils.isBlank(value)) {
            return null;
        }
        if (value.matches(BIGDECIMAL_PATTERN)) {
            return new BigDecimal(value);
        }
        return null;
    }


}
