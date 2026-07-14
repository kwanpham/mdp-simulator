package quandev.com.mdpsimulator.dto;

import tools.jackson.databind.JsonNode;

public record PssInboundSimulationResponse(
        String senderId,
        String receiverId,
        String process,
        String msgDefIdr,
        String bizMsgIdr,
        String msgId,
        String txId,
        String originalTxId,
        PssApiResponse apiResponse,
        JsonNode message
) {
}
