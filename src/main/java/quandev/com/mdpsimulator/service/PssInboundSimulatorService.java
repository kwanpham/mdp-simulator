package quandev.com.mdpsimulator.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import quandev.com.mdpsimulator.constant.PssConstants;
import quandev.com.mdpsimulator.dto.PssApiResponse;
import quandev.com.mdpsimulator.dto.PssInboundSimulationResponse;
import quandev.com.mdpsimulator.entity.PssFundTransferEntity;
import quandev.com.mdpsimulator.exception.PssBusinessException;
import quandev.com.mdpsimulator.repository.PssFundTransferRepository;
import quandev.com.mdpsimulator.util.JsonUtils;
import quandev.com.mdpsimulator.util.RefUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;

@Service
@RequiredArgsConstructor
public class PssInboundSimulatorService {

    private static final String DEFAULT_SENDER = "HVBKVNVX";
    private static final String DEFAULT_RECEIVER = "SGTTVNVX";
    private static final String DEFAULT_INQUIRY_SENDER = "SGTTVNVX";
    private static final String DEFAULT_INQUIRY_RECEIVER = "HVBKVNVX";
    private static final String DEFAULT_DEBTOR_ACCOUNT = "1223322233";
    private static final String DEFAULT_CREDITOR_ACCOUNT = "1877636388888";
    private static final BigDecimal DEFAULT_AMOUNT = new BigDecimal("10000");

    private final PssIncomingService incomingService;
    private final PssFundTransferRepository fundTransferRepository;

    public PssInboundSimulationResponse inquiry(String account, String senderId, String receiverId) {
        String resolvedSender = defaultIfBlank(senderId, DEFAULT_INQUIRY_SENDER);
        String resolvedReceiver = defaultIfBlank(receiverId, DEFAULT_INQUIRY_RECEIVER);
        JsonNode message = buildCamt003(resolvedSender, resolvedReceiver,
                defaultIfBlank(account, DEFAULT_CREDITOR_ACCOUNT));
        return execute(resolvedSender, PssConstants.Process.INQUIRY, resolvedReceiver, message,
                null, null);
    }

    public PssInboundSimulationResponse transfer(String creditorAccount, String debtorAccount,
                                                 BigDecimal amount, String senderId, String receiverId) {
        String resolvedSender = defaultIfBlank(senderId, DEFAULT_SENDER);
        String resolvedReceiver = defaultIfBlank(receiverId, DEFAULT_RECEIVER);
        JsonNode message = buildPacs008(
                resolvedSender,
                resolvedReceiver,
                defaultIfBlank(debtorAccount, DEFAULT_DEBTOR_ACCOUNT),
                defaultIfBlank(creditorAccount, DEFAULT_CREDITOR_ACCOUNT),
                amount == null ? DEFAULT_AMOUNT : amount
        );
        return execute(resolvedSender, PssConstants.Process.TRANSFER, resolvedReceiver, message,
                JsonUtils.getStringVal(message, "/Document/FIToFICstmrCdtTrf/CdtTrfTxInf/0/PmtId/TxId"),
                null);
    }

    public PssInboundSimulationResponse refund(String originalTxId, BigDecimal amount,
                                               String senderId, String receiverId) {
        String resolvedSender = defaultIfBlank(senderId, DEFAULT_SENDER);
        String resolvedReceiver = defaultIfBlank(receiverId, DEFAULT_RECEIVER);
        String resolvedOriginalTxId = defaultIfBlank(originalTxId, latestTransferTxId());
        JsonNode message = buildPacs004(resolvedSender, resolvedReceiver, resolvedOriginalTxId,
                amount == null ? DEFAULT_AMOUNT : amount);
        return execute(resolvedSender, PssConstants.Process.REFUND, resolvedReceiver, message,
                JsonUtils.getStringVal(message, "/Document/PmtRtr/TxInf/0/RtrId"),
                resolvedOriginalTxId);
    }

    public PssInboundSimulationResponse transactionInquiry(String originalTxId, String senderId, String receiverId) {
        String resolvedSender = defaultIfBlank(senderId, DEFAULT_SENDER);
        String resolvedReceiver = defaultIfBlank(receiverId, DEFAULT_RECEIVER);
        String resolvedOriginalTxId = defaultIfBlank(originalTxId, latestTransferTxId());
        JsonNode message = buildPacs028(resolvedSender, resolvedReceiver, resolvedOriginalTxId);
        return execute(resolvedSender, PssConstants.Process.TRANSACTION_INQUIRY, resolvedReceiver, message,
                null, resolvedOriginalTxId);
    }

    public PssInboundSimulationResponse transactionCopy(String originalTxId, String senderId, String receiverId) {
        String resolvedSender = defaultIfBlank(senderId, DEFAULT_INQUIRY_SENDER);
        String resolvedReceiver = defaultIfBlank(receiverId, DEFAULT_INQUIRY_RECEIVER);
        String resolvedOriginalTxId = defaultIfBlank(originalTxId, latestTransferTxId());
        JsonNode message = buildCamt033(resolvedSender, resolvedReceiver, resolvedOriginalTxId);
        return execute(resolvedSender, PssConstants.Process.TRANSACTION_COPY, resolvedReceiver, message,
                null, resolvedOriginalTxId);
    }

    private PssInboundSimulationResponse execute(String senderId, String process, String receiverId,
                                                 JsonNode message, String txId, String originalTxId) {
        String rawBody = message.toPrettyString();
        String msgId = messageId(message);
        PssApiResponse apiResponse;
        try {
            apiResponse = incomingService.receive(senderId, process, receiverId, rawBody, null, null);
        } catch (PssBusinessException e) {
            apiResponse = PssApiResponse.error(msgId, PssConstants.Core.PSS_BIC, senderId, process,
                    e.getCode(), e.getMessage());
        } catch (RuntimeException e) {
            apiResponse = PssApiResponse.error(msgId, PssConstants.Core.PSS_BIC, senderId, process,
                    PssConstants.ErrorCode.INTERNAL_SYSTEM_ERROR, PssConstants.ErrorMessage.INTERNAL_SYSTEM_ERROR);
        }

        return new PssInboundSimulationResponse(
                senderId,
                receiverId,
                process,
                JsonUtils.getStringVal(message, "/AppHdr/MsgDefIdr"),
                JsonUtils.getStringVal(message, "/AppHdr/BizMsgIdr"),
                msgId,
                txId,
                originalTxId,
                apiResponse,
                message
        );
    }

    private JsonNode buildCamt003(String senderId, String receiverId, String account) {
        ObjectNode root = baseMessage(senderId, receiverId,
                RefUtils.generateBizMsgIdr("0100", senderId), PssConstants.MessageDefinition.CAMT_003);
        JsonUtils.setJsonVal(root, "/Document/GetAcct/MsgHdr/MsgId",
                RefUtils.generateMsgId(PssConstants.MessagePrefix.ACCOUNT_INQUIRY, senderId));
        JsonUtils.setJsonVal(root, "/Document/GetAcct/MsgHdr/CreDtTm", Instant.now().toString());
        JsonUtils.setJsonVal(root, "/Document/GetAcct/AcctQryDef/AcctCrit/NewCrit/SchCrit/0/AcctId/0/EQ/Othr/Id",
                account);
        return root;
    }

    private JsonNode buildPacs008(String senderId, String receiverId, String debtorAccount,
                                  String creditorAccount, BigDecimal amount) {
        ObjectNode root = baseMessage(senderId, receiverId,
                RefUtils.generateBizMsgIdr("0200", senderId), PssConstants.MessageDefinition.PACS_008);
        String msgId = RefUtils.generateMsgId(PssConstants.MessagePrefix.PAYMENT, senderId);
        String txId = RefUtils.generateTxId("0200", senderId, null);
        JsonUtils.setJsonVal(root, "/Document/FIToFICstmrCdtTrf/GrpHdr/MsgId", msgId);
        JsonUtils.setJsonVal(root, "/Document/FIToFICstmrCdtTrf/GrpHdr/CreDtTm", Instant.now().toString());
        JsonUtils.setJsonVal(root, "/Document/FIToFICstmrCdtTrf/GrpHdr/NbOfTxs", "1");
        JsonUtils.setJsonVal(root, "/Document/FIToFICstmrCdtTrf/CdtTrfTxInf/0/PmtId/InstrId",
                RefUtils.nextTsIdStr());
        JsonUtils.setJsonVal(root, "/Document/FIToFICstmrCdtTrf/CdtTrfTxInf/0/PmtId/EndToEndId",
                RefUtils.nextTsIdStr());
        JsonUtils.setJsonVal(root, "/Document/FIToFICstmrCdtTrf/CdtTrfTxInf/0/PmtId/TxId", txId);
        JsonUtils.setJsonVal(root, "/Document/FIToFICstmrCdtTrf/CdtTrfTxInf/0/IntrBkSttlmAmt/Value",
                amount.toPlainString());
        JsonUtils.setJsonVal(root, "/Document/FIToFICstmrCdtTrf/CdtTrfTxInf/0/IntrBkSttlmAmt/Ccy",
                PssConstants.Core.DEFAULT_CURRENCY);
        JsonUtils.setJsonVal(root, "/Document/FIToFICstmrCdtTrf/CdtTrfTxInf/0/IntrBkSttlmDt",
                LocalDate.now().toString());
        JsonUtils.setJsonVal(root, "/Document/FIToFICstmrCdtTrf/CdtTrfTxInf/0/Dbtr/Nm", "SIMULATED SENDER");
        JsonUtils.setJsonVal(root, "/Document/FIToFICstmrCdtTrf/CdtTrfTxInf/0/DbtrAcct/Id/Othr/Id",
                debtorAccount);
        JsonUtils.setJsonVal(root, "/Document/FIToFICstmrCdtTrf/CdtTrfTxInf/0/DbtrAcct/Tp/Prtry", "ACCOUNT");
        JsonUtils.setJsonVal(root, "/Document/FIToFICstmrCdtTrf/CdtTrfTxInf/0/Cdtr/Nm", "SIMULATED RECEIVER");
        JsonUtils.setJsonVal(root, "/Document/FIToFICstmrCdtTrf/CdtTrfTxInf/0/CdtrAcct/Id/Othr/Id",
                creditorAccount);
        JsonUtils.setJsonVal(root, "/Document/FIToFICstmrCdtTrf/CdtTrfTxInf/0/CdtrAcct/Tp/Prtry", "ACCOUNT");
        JsonUtils.setJsonVal(root, "/Document/FIToFICstmrCdtTrf/CdtTrfTxInf/0/ChrgBr", "SLEV");
        JsonUtils.setJsonVal(root, "/Document/FIToFICstmrCdtTrf/CdtTrfTxInf/0/InstrForNxtAgt/0/InstrInf",
                "PSS inbound simulator transfer");
        return root;
    }

    private JsonNode buildPacs004(String senderId, String receiverId, String originalTxId, BigDecimal amount) {
        ObjectNode root = baseMessage(senderId, receiverId,
                RefUtils.generateBizMsgIdr("0300", senderId), PssConstants.MessageDefinition.PACS_004);
        JsonUtils.setJsonVal(root, "/Document/PmtRtr/GrpHdr/MsgId",
                RefUtils.generateMsgId(PssConstants.MessagePrefix.REFUND, senderId));
        JsonUtils.setJsonVal(root, "/Document/PmtRtr/GrpHdr/CreDtTm", Instant.now().toString());
        JsonUtils.setJsonVal(root, "/Document/PmtRtr/TxInf/0/RtrId", RefUtils.generateTxId("0300", senderId, null));
        JsonUtils.setJsonVal(root, "/Document/PmtRtr/TxInf/0/OrgnlTxId", originalTxId);
        JsonUtils.setJsonVal(root, "/Document/PmtRtr/TxInf/0/RtrdIntrBkSttlmAmt/Value", amount.toPlainString());
        JsonUtils.setJsonVal(root, "/Document/PmtRtr/TxInf/0/RtrdIntrBkSttlmAmt/Ccy",
                PssConstants.Core.DEFAULT_CURRENCY);
        return root;
    }

    private JsonNode buildPacs028(String senderId, String receiverId, String originalTxId) {
        ObjectNode root = baseMessage(senderId, receiverId,
                RefUtils.generateBizMsgIdr("0400", senderId), PssConstants.MessageDefinition.PACS_028);
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsReq/GrpHdr/MsgId",
                RefUtils.generateMsgId(PssConstants.MessagePrefix.TRANSACTION_INQUIRY, senderId));
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsReq/GrpHdr/CreDtTm", Instant.now().toString());
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsReq/TxInf/OrgnlTxId", originalTxId);
        return root;
    }

    private JsonNode buildCamt033(String senderId, String receiverId, String originalTxId) {
        ObjectNode root = baseMessage(senderId, receiverId,
                RefUtils.generateBizMsgIdr("0101", senderId), PssConstants.MessageDefinition.CAMT_033);
        String msgId = RefUtils.generateMsgId(PssConstants.MessagePrefix.TRANSACTION_COPY, senderId);
        JsonUtils.setJsonVal(root, "/Document/ReqForDplct/Assgnmt/Id", msgId);
        JsonUtils.setJsonVal(root, "/Document/ReqForDplct/Assgnmt/CreDtTm", Instant.now().toString());
        JsonUtils.setJsonVal(root, "/Document/ReqForDplct/Assgnmt/Assgnr/Agt/FinInstnId/ClrSysMmbId/MmbId",
                senderId);
        JsonUtils.setJsonVal(root, "/Document/ReqForDplct/Assgnmt/Assgne/Agt/FinInstnId/ClrSysMmbId/MmbId",
                receiverId);
        JsonUtils.setJsonVal(root, "/Document/ReqForDplct/Case/Id", msgId);
        JsonUtils.setJsonVal(root, "/Document/ReqForDplct/Case/Cretr/Agt/FinInstnId/ClrSysMmbId/MmbId", senderId);
        JsonUtils.setJsonVal(root,
                "/Document/ReqForDplct/SplmtryData/0/Envlp/Document/PmtSch/ShortBizId/TxId",
                originalTxId);
        JsonUtils.setJsonVal(root,
                "/Document/ReqForDplct/SplmtryData/0/Envlp/Document/PmtSch/ShortBizId/IntrBkSttlmDt",
                LocalDate.now().toString());
        return root;
    }

    private ObjectNode baseMessage(String senderId, String receiverId, String bizMsgIdr, String msgDefIdr) {
        ObjectNode root = JsonUtils.createObjectNode();
        JsonUtils.setJsonVal(root, "/AppHdr/Fr", memberNode(senderId));
        JsonUtils.setJsonVal(root, "/AppHdr/To", memberNode(receiverId));
        JsonUtils.setJsonVal(root, "/AppHdr/BizMsgIdr", bizMsgIdr);
        JsonUtils.setJsonVal(root, "/AppHdr/MsgDefIdr", msgDefIdr);
        JsonUtils.setJsonVal(root, "/AppHdr/BizSvc", PssConstants.Core.SERVICE_A2A);
        JsonUtils.setJsonVal(root, "/AppHdr/CreDt", Instant.now().toString());
        return root;
    }

    private JsonNode memberNode(String bic) {
        ObjectNode node = JsonUtils.createObjectNode();
        JsonUtils.setJsonVal(node, "/FIId/FinInstnId/ClrSysMmbId/MmbId", bic);
        return node;
    }

    private String messageId(JsonNode message) {
        String msgDefIdr = JsonUtils.getStringVal(message, "/AppHdr/MsgDefIdr");
        return switch (msgDefIdr) {
            case PssConstants.MessageDefinition.CAMT_003 ->
                    JsonUtils.getStringVal(message, "/Document/GetAcct/MsgHdr/MsgId");
            case PssConstants.MessageDefinition.PACS_008 ->
                    JsonUtils.getStringVal(message, "/Document/FIToFICstmrCdtTrf/GrpHdr/MsgId");
            case PssConstants.MessageDefinition.PACS_004 ->
                    JsonUtils.getStringVal(message, "/Document/PmtRtr/GrpHdr/MsgId");
            case PssConstants.MessageDefinition.PACS_028 ->
                    JsonUtils.getStringVal(message, "/Document/FIToFIPmtStsReq/GrpHdr/MsgId");
            case PssConstants.MessageDefinition.CAMT_033 ->
                    JsonUtils.getStringVal(message, "/Document/ReqForDplct/Case/Id");
            default -> JsonUtils.getStringVal(message, "/AppHdr/BizMsgIdr");
        };
    }

    private String latestTransferTxId() {
        return fundTransferRepository.findAll().stream()
                .max(Comparator.comparing(PssFundTransferEntity::getId))
                .map(PssFundTransferEntity::getTxId)
                .orElseThrow(() -> new PssBusinessException(PssConstants.ErrorCode.TRANSACTION_NOT_FOUND,
                        PssConstants.ErrorMessage.ORIGINAL_TRANSACTION_NOT_FOUND));
    }

    private String defaultIfBlank(String value, String defaultValue) {
        return StringUtils.hasText(value) ? value : defaultValue;
    }
}
