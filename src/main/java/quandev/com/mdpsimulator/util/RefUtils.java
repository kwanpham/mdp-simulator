package js.technology.sgbibft2commonlibrary.util;

import io.hypersistence.tsid.TSID;
import js.technology.sgbibft2commonlibrary.constant.DisputeConstant;
import js.technology.sgbibft2commonlibrary.constant.Iso8583Constant;
import js.technology.sgbibft2commonlibrary.entity.inquiry.TransactionInquiryInEntity;
import js.technology.sgbibft2commonlibrary.entity.inquiry.TransactionInquiryOutEntity;
import js.technology.sgbibft2commonlibrary.entity.report.ReportReconciliationNapasEntity;
import js.technology.sgbibft2commonlibrary.entity.report.ReportTimeoutTransNapasEntity;
import js.technology.sgbibft2commonlibrary.entity.transfer.TransactionTransferInEntity;
import js.technology.sgbibft2commonlibrary.entity.transfer.TransactionTransferOutEntity;
import lombok.NonNull;
import org.apache.commons.lang3.StringUtils;
import org.jpos.iso.ISOMsg;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class RefUtils {

    public static String generateRefIdInquiry(TransactionInquiryInEntity t) {
        return t.getDe011() + t.getDe012() + t.getDe013() + t.getDe032() + t.getDe041();
    }

    public static String generateRefIdInquiry(TransactionInquiryOutEntity t) {
        return t.getDe011() + t.getDe012() + t.getDe013() + t.getDe032() + t.getDe041();
    }

    public static String generateRefIdInquiry(ISOMsg isoMsg) {
        return isoMsg.getString(11) + isoMsg.getString(12) +
                isoMsg.getString(13) + isoMsg.getString(32) + isoMsg.getString(41);
    }


    public static String generateRefIdTransfer(TransactionTransferInEntity t) {
        return generateRefIdTransfer(t.getDe011() , t.getDe012() , t.getDe013() , t.getDe032() , t.getDe041());
    }

    public static String generateRefIdTransfer(TransactionTransferOutEntity t) {
        return generateRefIdTransfer(t.getDe011() , t.getDe012() , t.getDe013() , t.getDe032() , t.getDe041());
    }

    public static String generateRefIdTransfer(ReportReconciliationNapasEntity t) {
        return generateRefIdTransfer(t.getTxdSystemTrace() , t.getTxdLocalTime() , t.getTxdLocalDate() , t.getTxdSendingMember() , t.getTxdCardAcceptorTerminalId());
    }

    public static String generateRefIdTransfer(ReportTimeoutTransNapasEntity t) {
        return generateRefIdTransfer(t.getTxdSystemTrace() , t.getTxdLocalTime() , t.getTxdLocalDate() , t.getTxdSendingMember() , t.getTxdCardAcceptorTerminalId());
    }

    public static String generateRefIdTransfer(ISOMsg isoMsg) {
        return generateRefIdTransfer(isoMsg.getString(11) , isoMsg.getString(12) , isoMsg.getString(13) , isoMsg.getString(32) , isoMsg.getString(41));
    }

    public static String generateRefIdTransfer(String de011, String de012, String de013, String de032, String de041) {
        return  de011 + de012 + de013 + de032 + de041;
    }


    public static String generateDisputeSenderReference(@NonNull String messageType,
                                                        @NonNull String originalTrace,
                                                        @NonNull String disputeTypeCode) {

//        // 1. RRRR: Message type code for disputeRequest

        // 2. 9704xx: Acquirer ID from the original transaction

        // 3. MMDD: Current month and day
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("MMddHHmmssyyyy");
        String currentDate = LocalDateTime.now().format(dateFormatter);

        // 6. SSSS: Random part based on dispute type
        // First 2 characters are "02" for dispute service
        // Last 2 characters come from the DisputeType enum
        String randomPart = "02" + DisputeConstant.DisputeTypeCode.getDisputeTypeCode(disputeTypeCode).getCode();

        // 7. NNNNNN: Trace number from the original transaction (padded to 6 digits)


        // Concatenate all components
        return new StringBuilder()
                .append(messageType)
                .append(Iso8583Constant.BANK_DEFAULT_ID)
                .append(currentDate)
                .append(randomPart)
                .append(originalTrace)
                .toString();
    }


    public static String generateSenderRefId(@NonNull String restMti, String systemIdOrRefNumber) {
        LocalDateTime currentDate = LocalDateTime.now();
        String senderRefer_Prefix1 = restMti;
        String senderRefer_Prefix2 = Iso8583Constant.BANK_DEFAULT_ID;
        String senderRefer_Prefix3 = SystemDateUtils.formatMMdd(currentDate);
        String senderRefer_Prefix4 = SystemDateUtils.formatHHmmss(currentDate);
        String senderRefer_Prefix5 = SystemDateUtils.formatYYYY(currentDate);
        String senderRefer_Prefix6 = SystemRandomUtils.randomAlphanumeric(4).toLowerCase();
        String senderRefer_Prefix7 = "";

        if (StringUtils.isNotBlank(systemIdOrRefNumber)) {
            if (systemIdOrRefNumber.length() > 6) {
                senderRefer_Prefix7 = systemIdOrRefNumber.substring(systemIdOrRefNumber.length() - 6);
            } else {
                senderRefer_Prefix7 = StringUtils.leftPad(systemIdOrRefNumber, 6, '0');
            }
        } else {
            senderRefer_Prefix7 = SystemRandomUtils.randomNumeric(6);
        }

        return senderRefer_Prefix1 + senderRefer_Prefix2 + senderRefer_Prefix3 + senderRefer_Prefix4 + senderRefer_Prefix5 + senderRefer_Prefix6 + senderRefer_Prefix7;
    }

    public static String buildDisputeId(LocalDateTime localDateTime, String de063) {
        LocalDateTime localDateTimeUTC = localDateTime.atZone(ZoneId.systemDefault()).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();

        String Y = localDateTimeUTC.format(DateTimeFormatter.ofPattern("yyyy")).substring(3);
        String BIC = "SBIT";
        String transRef = de063.substring(de063.length() - 8);
        return Y + "B" + SystemRandomUtils.randomNumeric(2) + BIC + transRef;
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

