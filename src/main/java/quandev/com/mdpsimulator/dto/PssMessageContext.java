package quandev.com.mdpsimulator.dto;

import quandev.com.mdpsimulator.pss.PssMessageType;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;

public record PssMessageContext(
        String senderId,
        String receiverId,
        String process,
        String msgDefIdr,
        String bizMsgIdr,
        String msgId,
        String originalMsgId,
        String originalMsgDefIdr,
        String txId,
        String originalTxId,
        String transactionStatus,
        String reasonCode,
        String reasonDescription,
        String debtorAccount,
        String creditorAccount,
        BigDecimal amount,
        String currency,
        JsonNode rootNode,
        PssMessageType messageType
) {
}
