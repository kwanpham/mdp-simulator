package quandev.com.mdpsimulator.pss;

import org.springframework.stereotype.Component;
import quandev.com.mdpsimulator.constant.PssConstants;
import quandev.com.mdpsimulator.dto.PssMessageContext;
import quandev.com.mdpsimulator.exception.PssBusinessException;
import quandev.com.mdpsimulator.util.JsonUtils;
import quandev.com.mdpsimulator.util.MoneyCoverUtils;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;

@Component
public class PssMessageParser {

    public PssMessageContext parse(String senderId, String process, String receiverId, String rawBody) {
        JsonNode rootNode;
        try {
            rootNode = JsonUtils.toJsonNode(rawBody);
        } catch (Exception e) {
            throw new PssBusinessException(PssConstants.ErrorCode.FORMAT_INVALID,
                    PssConstants.ErrorMessage.FORMAT_INVALID);
        }

        String msgDefIdr = required(rootNode, "/AppHdr/MsgDefIdr");
        PssMessageType messageType = PssMessageType.fromProcessAndMessageDefinition(process, msgDefIdr)
                .orElseThrow(() -> new PssBusinessException(PssConstants.ErrorCode.FORMAT_INVALID,
                        PssConstants.ErrorMessage.FORMAT_INVALID));

        String appSender = JsonUtils.getStringVal(rootNode, "/AppHdr/Fr/FIId/FinInstnId/ClrSysMmbId/MmbId");
        String appReceiver = JsonUtils.getStringVal(rootNode, "/AppHdr/To/FIId/FinInstnId/ClrSysMmbId/MmbId");
        if (!appSender.isBlank() && !senderId.equals(appSender)) {
            throw new PssBusinessException(PssConstants.ErrorCode.INVALID_BIC, PssConstants.ErrorMessage.INVALID_BIC);
        }
        if (!appReceiver.isBlank() && !receiverId.equals(appReceiver)
                && !PssConstants.Core.PSS_BIC.equals(appReceiver)) {
            throw new PssBusinessException(PssConstants.ErrorCode.INVALID_BIC, PssConstants.ErrorMessage.INVALID_BIC);
        }

        return switch (messageType) {
            case ACCOUNT_INQUIRY -> parseInquiry(senderId, receiverId, process, rootNode, messageType);
            case TRANSFER -> parseTransfer(senderId, receiverId, process, rootNode, messageType);
            case TRANSFER_STATUS_NOTIFY, REFUND_STATUS_NOTIFY, TRANSACTION_INQUIRY_STATUS_NOTIFY ->
                    parsePacs002Inbound(senderId, receiverId, process, rootNode, messageType);
            case REFUND -> parseRefund(senderId, receiverId, process, rootNode, messageType);
            case TRANSACTION_INQUIRY -> parseTransactionInquiry(senderId, receiverId, process, rootNode, messageType);
            case TRANSACTION_COPY -> parseTransactionCopy(senderId, receiverId, process, rootNode, messageType);
        };
    }

    private PssMessageContext parseInquiry(String senderId, String receiverId, String process,
                                           JsonNode rootNode, PssMessageType messageType) {
        String account = firstNonBlank(
                JsonUtils.getStringVal(rootNode, "/Document/GetAcct/AcctQryDef/AcctCrit/NewCrit/SchCrit/0/AcctId/0/EQ/Othr/Id"),
                JsonUtils.getStringVal(rootNode, "/Document/GetAcct/AcctQryDef/AcctCrit/NewCrit/SchCrit/0/AcctId/EQ/Othr/Id")
        );
        return base(senderId, receiverId, process, rootNode, messageType,
                required(rootNode, "/Document/GetAcct/MsgHdr/MsgId"),
                null, null, null, null, null, null, null, null, account, null,
                PssConstants.Core.DEFAULT_CURRENCY);
    }

    private PssMessageContext parseTransfer(String senderId, String receiverId, String process,
                                            JsonNode rootNode, PssMessageType messageType) {
        String base = "/Document/FIToFICstmrCdtTrf/CdtTrfTxInf/0";
        return base(senderId, receiverId, process, rootNode, messageType,
                required(rootNode, "/Document/FIToFICstmrCdtTrf/GrpHdr/MsgId"),
                null, null,
                required(rootNode, base + "/PmtId/TxId"),
                null, null, null, null,
                JsonUtils.getStringVal(rootNode, base + "/DbtrAcct/Id/Othr/Id"),
                JsonUtils.getStringVal(rootNode, base + "/CdtrAcct/Id/Othr/Id"),
                amount(rootNode, base + "/IntrBkSttlmAmt/Value"),
                currency(rootNode, base + "/IntrBkSttlmAmt/Ccy"));
    }

    private PssMessageContext parseRefund(String senderId, String receiverId, String process,
                                          JsonNode rootNode, PssMessageType messageType) {
        String base = "/Document/PmtRtr/TxInf/0";
        return base(senderId, receiverId, process, rootNode, messageType,
                required(rootNode, "/Document/PmtRtr/GrpHdr/MsgId"),
                null, null,
                required(rootNode, base + "/RtrId"),
                required(rootNode, base + "/OrgnlTxId"), null, null, null,
                null, null,
                amount(rootNode, base + "/RtrdIntrBkSttlmAmt/Value"),
                currency(rootNode, base + "/RtrdIntrBkSttlmAmt/Ccy"));
    }

    private PssMessageContext parseTransactionInquiry(String senderId, String receiverId, String process,
                                                      JsonNode rootNode, PssMessageType messageType) {
        return base(senderId, receiverId, process, rootNode, messageType,
                required(rootNode, "/Document/FIToFIPmtStsReq/GrpHdr/MsgId"),
                null, null,
                null,
                required(rootNode, "/Document/FIToFIPmtStsReq/TxInf/OrgnlTxId"),
                null, null, null,
                null, null, null, PssConstants.Core.DEFAULT_CURRENCY);
    }

    private PssMessageContext parsePacs002Inbound(String senderId, String receiverId, String process,
                                                  JsonNode rootNode, PssMessageType messageType) {
        String originalMsgId = firstNonBlank(
                JsonUtils.getStringVal(rootNode, "/Document/FIToFIPmtStsRpt/OrgnlGrpInfAndSts/0/OrgnlMsgId"),
                JsonUtils.getStringVal(rootNode, "/Document/FIToFIPmtStsRpt/OrgnlGrpInfAndSts/OrgnlMsgId"),
                JsonUtils.getStringVal(rootNode, "/Payload/Document/FIToFIPmtStsRpt/OrgnlGrpInfAndSts/OrgnlMsgId")
        );
        String originalMsgDefIdr = firstNonBlank(
                JsonUtils.getStringVal(rootNode, "/Document/FIToFIPmtStsRpt/OrgnlGrpInfAndSts/0/OrgnlMsgNmId"),
                JsonUtils.getStringVal(rootNode, "/Document/FIToFIPmtStsRpt/OrgnlGrpInfAndSts/OrgnlMsgNmId"),
                JsonUtils.getStringVal(rootNode, "/Payload/Document/FIToFIPmtStsRpt/OrgnlGrpInfAndSts/OrgnlMsgNmId")
        );
        String originalTxId = firstNonBlank(
                JsonUtils.getStringVal(rootNode, "/Document/FIToFIPmtStsRpt/TxInfAndSts/0/OrgnlTxId"),
                JsonUtils.getStringVal(rootNode, "/Document/FIToFIPmtStsRpt/TxInfAndSts/OrgnlTxId"),
                JsonUtils.getStringVal(rootNode, "/Payload/Document/FIToFIPmtStsRpt/TxInfAndSts/OrgnlTxId")
        );
        String txStatus = firstNonBlank(
                JsonUtils.getStringVal(rootNode, "/Document/FIToFIPmtStsRpt/TxInfAndSts/0/TxSts"),
                JsonUtils.getStringVal(rootNode, "/Document/FIToFIPmtStsRpt/TxInfAndSts/TxSts"),
                JsonUtils.getStringVal(rootNode, "/Document/FIToFIPmtStsRpt/OrgnlGrpInfAndSts/0/GrpSts"),
                JsonUtils.getStringVal(rootNode, "/Document/FIToFIPmtStsRpt/OrgnlGrpInfAndSts/GrpSts"),
                JsonUtils.getStringVal(rootNode, "/Payload/Document/FIToFIPmtStsRpt/TxInfAndSts/TxSts")
        );
        String reasonCode = firstNonBlank(
                JsonUtils.getStringVal(rootNode, "/Document/FIToFIPmtStsRpt/TxInfAndSts/0/StsRsnInf/0/Rsn/Prtry"),
                JsonUtils.getStringVal(rootNode, "/Document/FIToFIPmtStsRpt/TxInfAndSts/StsRsnInf/Rsn/Prtry"),
                JsonUtils.getStringVal(rootNode, "/Document/FIToFIPmtStsRpt/OrgnlGrpInfAndSts/0/StsRsnInf/0/Rsn/Prtry"),
                JsonUtils.getStringVal(rootNode, "/Document/FIToFIPmtStsRpt/OrgnlGrpInfAndSts/StsRsnInf/Rsn/Prtry"),
                JsonUtils.getStringVal(rootNode, "/Payload/Document/FIToFIPmtStsRpt/OrgnlGrpInfAndSts/StsRsnInf/Rsn/Prtry")
        );
        String reasonDescription = firstNonBlank(
                JsonUtils.getStringVal(rootNode, "/Document/FIToFIPmtStsRpt/TxInfAndSts/0/StsRsnInf/0/AddtlInf/0"),
                JsonUtils.getStringVal(rootNode, "/Document/FIToFIPmtStsRpt/TxInfAndSts/StsRsnInf/AddtlInf"),
                JsonUtils.getStringVal(rootNode, "/Document/FIToFIPmtStsRpt/OrgnlGrpInfAndSts/0/StsRsnInf/0/AddtlInf/0"),
                JsonUtils.getStringVal(rootNode, "/Document/FIToFIPmtStsRpt/OrgnlGrpInfAndSts/StsRsnInf/AddtlInf")
        );
        if (originalTxId.isBlank() && originalMsgId.isBlank()) {
            throw new PssBusinessException(PssConstants.ErrorCode.FORMAT_INVALID,
                    PssConstants.ErrorMessage.FORMAT_INVALID + ": original reference");
        }
        if (txStatus.isBlank()) {
            throw new PssBusinessException(PssConstants.ErrorCode.FORMAT_INVALID,
                    PssConstants.ErrorMessage.FORMAT_INVALID + ": transaction status");
        }

        return base(senderId, receiverId, process, rootNode, messageType,
                firstNonBlank(
                        JsonUtils.getStringVal(rootNode, "/Document/FIToFIPmtStsRpt/GrpHdr/MsgId"),
                        JsonUtils.getStringVal(rootNode, "/Payload/Document/FIToFIPmtStsRpt/GrpHdr/MsgId")
                ),
                originalMsgId, originalMsgDefIdr, null, originalTxId, txStatus,
                reasonCode, reasonDescription, null, null, null, PssConstants.Core.DEFAULT_CURRENCY);
    }

    private PssMessageContext parseTransactionCopy(String senderId, String receiverId, String process,
                                                   JsonNode rootNode, PssMessageType messageType) {
        String originalTxId = firstNonBlank(
                JsonUtils.getStringVal(rootNode,
                        "/Document/ReqForDplct/SplmtryData/0/Envlp/Document/PmtSch/ShortBizId/TxId"),
                JsonUtils.getStringVal(rootNode,
                        "/Document/ReqForDplct/SplmtryData/0/Envlp/Document/PmtSch/ShrtBizId/TxId"),
                JsonUtils.getStringVal(rootNode,
                        "/Payload/Document/ReqForDplct/SplmtryData/0/Envlp/Document/PmtSch/ShrtBizId/TxId")
        );
        if (originalTxId.isBlank()) {
            throw new PssBusinessException(PssConstants.ErrorCode.FORMAT_INVALID,
                    PssConstants.ErrorMessage.FORMAT_INVALID + ": original TxId");
        }
        String msgId = firstNonBlank(
                JsonUtils.getStringVal(rootNode, "/Document/ReqForDplct/Case/Id"),
                JsonUtils.getStringVal(rootNode, "/Document/ReqForDplct/Assgnmt/Id"),
                JsonUtils.getStringVal(rootNode, "/Payload/Document/ReqForDplct/Case/Id")
        );
        if (msgId.isBlank()) {
            throw new PssBusinessException(PssConstants.ErrorCode.FORMAT_INVALID,
                    PssConstants.ErrorMessage.FORMAT_INVALID + ": camt.033 message id");
        }
        return base(senderId, receiverId, process, rootNode, messageType,
                msgId, null, null, null, originalTxId, null, null, null,
                null, null, null, PssConstants.Core.DEFAULT_CURRENCY);
    }

    private PssMessageContext base(String senderId, String receiverId, String process, JsonNode rootNode,
                                   PssMessageType messageType, String msgId, String originalMsgId,
                                   String originalMsgDefIdr, String txId, String originalTxId,
                                   String transactionStatus, String reasonCode, String reasonDescription,
                                   String debtorAccount, String creditorAccount, BigDecimal amount, String currency) {
        return new PssMessageContext(
                senderId,
                receiverId,
                process,
                messageType.messageDefinition(),
                required(rootNode, "/AppHdr/BizMsgIdr"),
                msgId,
                originalMsgId,
                originalMsgDefIdr,
                txId,
                originalTxId,
                transactionStatus,
                reasonCode,
                reasonDescription,
                debtorAccount,
                creditorAccount,
                amount,
                currency,
                rootNode,
                messageType
        );
    }

    private String required(JsonNode rootNode, String path) {
        try {
            return JsonUtils.getStringValRequired(rootNode, path);
        } catch (RuntimeException e) {
            throw new PssBusinessException(PssConstants.ErrorCode.FORMAT_INVALID,
                    PssConstants.ErrorMessage.FORMAT_INVALID + ": " + path);
        }
    }

    private BigDecimal amount(JsonNode rootNode, String path) {
        BigDecimal amount = MoneyCoverUtils.stringToBigDecimalSafe(JsonUtils.getStringVal(rootNode, path));
        if (amount == null || amount.signum() <= 0) {
            throw new PssBusinessException(PssConstants.ErrorCode.INVALID_AMOUNT,
                    PssConstants.ErrorMessage.INVALID_AMOUNT);
        }
        return amount;
    }

    private String currency(JsonNode rootNode, String path) {
        String currency = JsonUtils.getStringVal(rootNode, path);
        return currency.isBlank() ? PssConstants.Core.DEFAULT_CURRENCY : currency;
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }
}
