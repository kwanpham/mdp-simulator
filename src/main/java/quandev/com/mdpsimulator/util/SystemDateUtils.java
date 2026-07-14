package js.technology.sgbibft2commonlibrary.util;

import lombok.experimental.UtilityClass;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

@UtilityClass
public class SystemDateUtils {

    private static final DateTimeFormatter oracleDTformatter = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss");

    public static DateTimeFormatter FORMAT_TIMESTAMP_XXX = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX");
    public static DateTimeFormatter FORMAT_TIMESTAMP_Z = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");
    public static DateTimeFormatter FORMAT_DATE_yyyy_MM_dd = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    public static DateTimeFormatter FORMAT_DATE_yyyyMMdd = DateTimeFormatter.ofPattern("yyyyMMdd");
    public static DateTimeFormatter FORMAT_DATETIME_MMddHHmmss = DateTimeFormatter.ofPattern("MMddHHmmss");
    public static DateTimeFormatter FORMAT_DATETIME_yyyyMMddHHmmss = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    public static DateTimeFormatter FORMAT_DATE_MMdd = DateTimeFormatter.ofPattern("MMdd");
    public static DateTimeFormatter FORMAT_TIME_HHmmss = DateTimeFormatter.ofPattern("HHmmss");
    public static DateTimeFormatter FORMAT_DATE_yyyy = DateTimeFormatter.ofPattern("yyyy");
    public static DateTimeFormatter FORMAT_DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    public static DateTimeFormatter FORMAT_DATE_TIME_REQUEST_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    public static ZonedDateTime parseTimestampZtoZoneDateTime(String timeStamp) {
        return ZonedDateTime.parse(timeStamp, FORMAT_TIMESTAMP_Z);
    }

    public static ZonedDateTime parseTimeStampXXXtoZoneDateTime(String timeStamp) {
        return ZonedDateTime.parse(timeStamp, FORMAT_TIMESTAMP_XXX);
    }

    public static LocalDateTime parseDateTime(String date) {
        return LocalDateTime.parse(date, FORMAT_DATE_TIME);
    }

    public static LocalDate parseDateWithDash(String date) {
        return LocalDate.parse(date, FORMAT_DATE_yyyy_MM_dd);
    }

    public static String formatTimeStampXXX(LocalDateTime localDateTime) {
        return FORMAT_TIMESTAMP_XXX.format(localDateTime.atZone(ZoneId.systemDefault()));
    }

    public static String formatYYYY(LocalDateTime localDateTime) {
        return FORMAT_DATE_yyyy.format(localDateTime);
    }

    public static String formatDateTime(LocalDateTime localDateTime) {
        return FORMAT_TIMESTAMP_XXX.format(localDateTime.atZone(ZoneId.systemDefault()));
    }

    public static String formatDateTimeWithDash(LocalDateTime localDateTime) {
        return FORMAT_DATE_TIME.format(localDateTime.atZone(ZoneId.systemDefault()));
    }


    public static String formatTimeStampZGMT0(LocalDateTime localDateTime) {
        ZonedDateTime ldtZoned = localDateTime.atZone(ZoneId.systemDefault());
        ZonedDateTime utcZoned = ldtZoned.withZoneSameInstant(ZoneId.of("UTC"));
        return FORMAT_TIMESTAMP_Z.format(utcZoned);
    }

    public static String formatTimeStampZGMT7(LocalDateTime localDateTime) {
        ZonedDateTime ldtZoned = localDateTime.atZone(ZoneId.systemDefault());
        ZonedDateTime utcZoned = ldtZoned.withZoneSameInstant(ZoneId.of("GMT+7"));
        return FORMAT_TIMESTAMP_Z.format(utcZoned);
    }

    public static String formatDateYyyy_MM_dd(LocalDateTime date) {
        return FORMAT_DATE_yyyy_MM_dd.format(date);
    }

    public static String formatMMddHHmmss(LocalDateTime date) {
        return FORMAT_DATETIME_MMddHHmmss.format(date);
    }

    public static String formatMMdd(LocalDateTime date) {
        return FORMAT_DATE_MMdd.format(date);
    }

    public static String formatHHmmss(LocalDateTime date) {
        return FORMAT_TIME_HHmmss.format(date);
    }

    public static String formatYYYYMMdd(LocalDateTime date) {
        return FORMAT_DATE_yyyyMMdd.format(date);
    }

    public static String formatDateTimeOracle(LocalDateTime date) {
        return oracleDTformatter.format(date);
    }

    public static String formatYyyyMMddHHmmss(LocalDateTime date) {
        return FORMAT_DATETIME_yyyyMMddHHmmss.format(date);
    }

    public static String generateRequestDateTimeFPT(LocalDateTime date) {
        return FORMAT_DATE_TIME_REQUEST_TIME.format(date);
    }

    public static LocalDateTime parseNpToLocalDateTime(String dateString) {
        if (dateString == null || dateString.isEmpty()) {
            throw new IllegalArgumentException("Invalid date string");
        }

        DateTimeFormatter formatter;
        if (dateString.indexOf('T') >= 0) {
            if (dateString.indexOf('+') >= 0) {
                formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX");
            } else if (dateString.endsWith("Z")) {
                formatter = DateTimeFormatter.ISO_DATE_TIME;
            } else {
                formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
            }
        } else {
            formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        }

        LocalDateTime result;
        try {
            result = LocalDateTime.parse(dateString, formatter);
        } catch (DateTimeParseException e) {
            LocalDate date = LocalDate.parse(dateString, formatter);
            result = date.atStartOfDay();
        }

        return result;
    }

}
