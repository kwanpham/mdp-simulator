package quandev.com.mdpsimulator.pss;

import org.springframework.stereotype.Component;
import quandev.com.mdpsimulator.constant.PssConstants;
import quandev.com.mdpsimulator.dto.PssMessageContext;
import quandev.com.mdpsimulator.entity.PssFundTransferEntity;
import quandev.com.mdpsimulator.util.JsonUtils;
import quandev.com.mdpsimulator.util.RefUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import java.time.Instant;

@Component
public class PssIso20022MessageBuilder {

    public JsonNode buildCamt004(PssMessageContext context, String accountName,
                                 String statusCode, String statusMessage) {
        ObjectNode root = JsonUtils.createObjectNode();
        appHdr(root, context, PssConstants.MessageDefinition.CAMT_004,
                PssConstants.MessagePrefix.ACCOUNT_INQUIRY_RESPONSE);
        String msgId = RefUtils.generateMsgId(PssConstants.MessagePrefix.ACCOUNT_INQUIRY_RESPONSE,
                PssConstants.Core.PSS_BIC);
        JsonUtils.setJsonVal(root, "/Document/RptOrErr/MsgHdr/MsgId", msgId);
        JsonUtils.setJsonVal(root, "/Document/RptOrErr/MsgHdr/CreDtTm", Instant.now().toString());
        JsonUtils.setJsonVal(root, "/Document/RptOrErr/OrgnlBizQry/MsgId", context.msgId());
        JsonUtils.setJsonVal(root, "/Document/RptOrErr/AcctRpt/0/AcctId/Othr/Id", context.creditorAccount());
        JsonUtils.setJsonVal(root, "/Document/RptOrErr/AcctRpt/0/AcctNm", accountName);
        JsonUtils.setJsonVal(root, "/Document/RptOrErr/AcctRpt/0/Ccy", PssConstants.Core.DEFAULT_CURRENCY);
        JsonUtils.setJsonVal(root, "/Document/RptOrErr/AcctRpt/0/Sts/Cd", statusCode);
        JsonUtils.setJsonVal(root, "/Document/RptOrErr/AcctRpt/0/Sts/Rsn", statusMessage);
        return root;
    }

    public JsonNode buildPacs002(PssMessageContext context, String txStatus,
                                 String reasonCode, String reasonDescription) {
        ObjectNode root = JsonUtils.createObjectNode();
        appHdr(root, context, PssConstants.MessageDefinition.PACS_002,
                PssConstants.MessagePrefix.PAYMENT_STATUS);
        String msgId = RefUtils.generateMsgId(PssConstants.MessagePrefix.PAYMENT_STATUS,
                PssConstants.Core.PSS_BIC);
        String originalTxId = context.txId() == null ? context.originalTxId() : context.txId();
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/GrpHdr/MsgId", msgId);
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/GrpHdr/CreDtTm", Instant.now().toString());
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/GrpHdr/InstgAgt", memberNode(PssConstants.Core.PSS_BIC));
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/GrpHdr/InstdAgt", memberNode(context.senderId()));
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/OrgnlGrpInfAndSts/0/OrgnlMsgId", context.msgId());
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/OrgnlGrpInfAndSts/0/OrgnlMsgNmId", context.msgDefIdr());
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/OrgnlGrpInfAndSts/0/GrpSts", txStatus);
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/TxInfAndSts/0/OrgnlTxId", originalTxId == null ? "" : originalTxId);
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/TxInfAndSts/0/TxSts", txStatus);
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/TxInfAndSts/0/AcctSvcrRef", RefUtils.nextTsIdStr());
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/TxInfAndSts/0/InstgAgt", memberNode(context.senderId()));
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/TxInfAndSts/0/InstdAgt", memberNode(context.receiverId()));
        if (context.amount() != null) {
            JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/TxInfAndSts/0/OrgnlTxRef/IntrBkSttlmAmt/Value",
                    context.amount().toPlainString());
            JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/TxInfAndSts/0/OrgnlTxRef/IntrBkSttlmAmt/Ccy",
                    context.currency());
        }
        if (reasonCode != null && !reasonCode.isBlank()) {
            JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/TxInfAndSts/0/StsRsnInf/0/Rsn/Prtry", reasonCode);
            JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/TxInfAndSts/0/StsRsnInf/0/AddtlInf/0",
                    reasonDescription == null ? "" : reasonDescription);
        }
        return root;
    }

    public JsonNode buildPacs002FromTransfer(PssFundTransferEntity transfer) {
        ObjectNode root = JsonUtils.createObjectNode();
        JsonUtils.setJsonVal(root, "/AppHdr/Fr", memberNode(PssConstants.Core.PSS_BIC));
        JsonUtils.setJsonVal(root, "/AppHdr/To", memberNode(transfer.getDebtorAgentId()));
        JsonUtils.setJsonVal(root, "/AppHdr/BizMsgIdr", transfer.getBizMsgIdr());
        JsonUtils.setJsonVal(root, "/AppHdr/MsgDefIdr", PssConstants.MessageDefinition.PACS_002);
        JsonUtils.setJsonVal(root, "/AppHdr/BizSvc", PssConstants.Core.SERVICE_A2A);
        JsonUtils.setJsonVal(root, "/AppHdr/CreDt", Instant.now().toString());
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/GrpHdr/MsgId",
                RefUtils.generateMsgId(PssConstants.MessagePrefix.PAYMENT_STATUS, PssConstants.Core.PSS_BIC));
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/GrpHdr/CreDtTm", Instant.now().toString());
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/OrgnlGrpInfAndSts/0/OrgnlMsgId", transfer.getMsgId());
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/OrgnlGrpInfAndSts/0/OrgnlMsgNmId",
                PssConstants.MessageDefinition.PACS_008);
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/OrgnlGrpInfAndSts/0/GrpSts",
                transfer.getTransactionStatus());
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/TxInfAndSts/0/OrgnlTxId", transfer.getTxId());
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/TxInfAndSts/0/TxSts", transfer.getTransactionStatus());
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/TxInfAndSts/0/AcctSvcrRef", transfer.getTcnlRefId());
        if (transfer.getReasonCode() != null && !transfer.getReasonCode().isBlank()) {
            JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/TxInfAndSts/0/StsRsnInf/0/Rsn/Prtry",
                    transfer.getReasonCode());
            JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/TxInfAndSts/0/StsRsnInf/0/AddtlInf/0",
                    transfer.getReasonDescription());
        }
        return root;
    }

    public JsonNode buildPacs002StatusNotify(PssMessageContext context) {
        ObjectNode root = JsonUtils.createObjectNode();
        appHdr(root, context, PssConstants.MessageDefinition.PACS_002,
                PssConstants.MessagePrefix.PAYMENT_STATUS);
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/GrpHdr/MsgId",
                RefUtils.generateMsgId(PssConstants.MessagePrefix.PAYMENT_STATUS, PssConstants.Core.PSS_BIC));
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/GrpHdr/CreDtTm", Instant.now().toString());
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/GrpHdr/InstgAgt", memberNode(PssConstants.Core.PSS_BIC));
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/GrpHdr/InstdAgt", memberNode(context.senderId()));
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/OrgnlGrpInfAndSts/0/OrgnlMsgId",
                context.originalMsgId() == null ? "" : context.originalMsgId());
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/OrgnlGrpInfAndSts/0/OrgnlMsgNmId",
                context.originalMsgDefIdr() == null ? "" : context.originalMsgDefIdr());
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/OrgnlGrpInfAndSts/0/GrpSts",
                context.transactionStatus());
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/TxInfAndSts/0/OrgnlTxId",
                context.originalTxId() == null ? "" : context.originalTxId());
        JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/TxInfAndSts/0/TxSts", context.transactionStatus());
        if (context.reasonCode() != null && !context.reasonCode().isBlank()) {
            JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/TxInfAndSts/0/StsRsnInf/0/Rsn/Prtry",
                    context.reasonCode());
            JsonUtils.setJsonVal(root, "/Document/FIToFIPmtStsRpt/TxInfAndSts/0/StsRsnInf/0/AddtlInf/0",
                    context.reasonDescription() == null ? "" : context.reasonDescription());
        }
        return root;
    }

    public JsonNode buildCamt034Copy(PssMessageContext context, JsonNode originalMessage, String originalMsgDefIdr) {
        ObjectNode root = JsonUtils.createObjectNode();
        String msgId = RefUtils.generateMsgId(PssConstants.MessagePrefix.TRANSACTION_COPY_RESPONSE,
                PssConstants.Core.PSS_BIC);
        JsonUtils.setJsonVal(root, "/AppHdr/Fr", memberNode(PssConstants.Core.PSS_BIC));
        JsonUtils.setJsonVal(root, "/AppHdr/To", memberNode(context.senderId()));
        JsonUtils.setJsonVal(root, "/AppHdr/BizMsgIdr",
                RefUtils.generateBizMsgIdr("0101", PssConstants.Core.PSS_BIC));
        JsonUtils.setJsonVal(root, "/AppHdr/MsgDefIdr", PssConstants.MessageDefinition.CAMT_034);
        JsonUtils.setJsonVal(root, "/AppHdr/BizSvc", PssConstants.Core.SERVICE_A2A);
        JsonUtils.setJsonVal(root, "/AppHdr/CreDt", Instant.now().toString());

        JsonUtils.setJsonVal(root, "/Document/Dplct/Assgnmt/Id", msgId);
        JsonUtils.setJsonVal(root, "/Document/Dplct/Assgnmt/Assgnr/Agt/FinInstnId/ClrSysMmbId/MmbId",
                PssConstants.Core.PSS_BIC);
        JsonUtils.setJsonVal(root, "/Document/Dplct/Assgnmt/Assgne/Agt/FinInstnId/ClrSysMmbId/MmbId",
                context.senderId());
        JsonUtils.setJsonVal(root, "/Document/Dplct/Assgnmt/CreDtTm", Instant.now().toString());
        JsonUtils.setJsonVal(root, "/Document/Dplct/Case/Id", context.msgId());
        JsonUtils.setJsonVal(root, "/Document/Dplct/Case/Cretr/Agt/FinInstnId/ClrSysMmbId/MmbId",
                context.senderId());
        JsonUtils.setJsonVal(root, "/Document/Dplct/Dplct/Tp", originalMsgDefIdr);
        JsonNode originalDocument = originalMessage.at("/Document");
        if (originalDocument.isMissingNode()) {
            originalDocument = originalMessage.at("/Payload/Document");
        }
        JsonUtils.setJsonVal(root, "/Document/Dplct/Dplct/Data/Any/Document", originalDocument);
        return root;
    }

    private void appHdr(ObjectNode root, PssMessageContext context, String msgDefIdr, String messagePrefix) {
        JsonUtils.setJsonVal(root, "/AppHdr/Fr", memberNode(PssConstants.Core.PSS_BIC));
        JsonUtils.setJsonVal(root, "/AppHdr/To", memberNode(context.senderId()));
        JsonUtils.setJsonVal(root, "/AppHdr/BizMsgIdr",
                RefUtils.generateBizMsgIdr(servicePrefix(context.process()), PssConstants.Core.PSS_BIC));
        JsonUtils.setJsonVal(root, "/AppHdr/MsgDefIdr", msgDefIdr);
        JsonUtils.setJsonVal(root, "/AppHdr/BizSvc", PssConstants.Core.SERVICE_A2A);
        JsonUtils.setJsonVal(root, "/AppHdr/CreDt", Instant.now().toString());
        JsonUtils.setJsonVal(root, "/Document/_meta/MsgPrefix", messagePrefix);
    }

    private String servicePrefix(String process) {
        return switch (process) {
            case PssConstants.Process.INQUIRY -> "0100";
            case PssConstants.Process.REFUND -> "0300";
            case PssConstants.Process.TRANSACTION_INQUIRY -> "0400";
            default -> PssConstants.MessagePrefix.BUSINESS_MESSAGE;
        };
    }

    private JsonNode memberNode(String bic) {
        ObjectNode node = JsonUtils.createObjectNode();
        JsonUtils.setJsonVal(node, "/FIId/FinInstnId/ClrSysMmbId/MmbId", bic == null ? "" : bic);
        return node;
    }
}
