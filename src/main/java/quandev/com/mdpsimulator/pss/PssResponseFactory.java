package quandev.com.mdpsimulator.pss;

import quandev.com.mdpsimulator.constant.PssConstants;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class PssResponseFactory {

    private PssResponseFactory() {
    }

    public static Map<String, Object> apiResponse(String messageId, String from, String to, String process,
                                                  String code, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("headerResponse", Map.of(
                "messageId", messageId == null || messageId.isBlank() ? UUID.randomUUID().toString().replace("-", "") : messageId,
                "createDate", Instant.now().toString(),
                "from", from,
                "to", to,
                "process", process
        ));
        body.put("responseStatus", Map.of(
                "code", code,
                "message", message
        ));
        return body;
    }

    public static Map<String, Object> pacs002(String senderId, String receiverId, String originalMsgId,
                                              String originalTxId, String txStatus, String reasonCode,
                                              String reasonDescription) {
        String now = Instant.now().toString();
        Map<String, Object> stsRsn = Map.of(
                "Rsn", Map.of("Prtry", reasonCode == null ? "" : reasonCode),
                "AddtlInf", new String[]{reasonDescription == null ? "Accepted for processing" : reasonDescription}
        );

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("AppHdr", Map.of(
                "Fr", member(PssConstants.Core.PSS_BIC),
                "To", member(senderId),
                "BizMsgIdr", id(PssConstants.MessagePrefix.BUSINESS_MESSAGE, PssConstants.Core.PSS_BIC),
                "MsgDefIdr", PssConstants.MessageDefinition.PACS_002,
                "BizSvc", PssConstants.Core.SERVICE_A2A,
                "CreDt", now
        ));
        body.put("Document", Map.of(
                "FIToFIPmtStsRpt", Map.of(
                        "GrpHdr", Map.of(
                                "MsgId", id(PssConstants.MessagePrefix.PAYMENT_STATUS, PssConstants.Core.PSS_BIC),
                                "CreDtTm", now,
                                "InstgAgt", member(PssConstants.Core.PSS_BIC),
                                "InstdAgt", member(receiverId)
                        ),
                        "OrgnlGrpInfAndSts", new Object[]{
                                Map.of(
                                        "OrgnlMsgId", originalMsgId == null ? "" : originalMsgId,
                                        "OrgnlMsgNmId", "pacs.008.001.13",
                                        "StsRsnInf", new Object[]{stsRsn}
                                )
                        },
                        "TxInfAndSts", new Object[]{
                                Map.of(
                                        "OrgnlTxId", originalTxId == null ? "" : originalTxId,
                                        "TxSts", txStatus,
                                        "StsRsnInf", new Object[]{stsRsn},
                                        "InstgAgt", member(senderId),
                                        "InstdAgt", member(receiverId)
                                )
                        }
                )
        ));
        return body;
    }

    public static Map<String, Object> member(String bic) {
        return Map.of("FIId", Map.of("FinInstnId", Map.of("ClrSysMmbId", Map.of("MmbId", bic))));
    }

    public static String id(String prefix, String bic) {
        String compact = Instant.now().toString().replaceAll("[^0-9]", "");
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        return (prefix + bic + compact + suffix).substring(0, Math.min(35, prefix.length() + bic.length() + compact.length() + suffix.length()));
    }
}
