package quandev.com.mdpsimulator.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import quandev.com.mdpsimulator.api.PssBankWebhookApi;
import quandev.com.mdpsimulator.constant.PssConstants;
import quandev.com.mdpsimulator.dto.PssApiResponse;
import quandev.com.mdpsimulator.dto.PssMessageContext;
import quandev.com.mdpsimulator.pss.PssMessageType;
import tools.jackson.databind.JsonNode;

@Slf4j
@Service
@RequiredArgsConstructor
public class PssBankWebhookService {

    private final PssBankWebhookApi bankWebhookApi;

    @Value("${pss.bank.webhook.enabled:false}")
    private boolean webhookEnabled;

    @Value("${pss.bank.authorization:}")
    private String authorization;

    @Value("${pss.bank.signature:}")
    private String signature;

    public boolean send(PssMessageContext context, JsonNode message) {
        if (!requiresWebhook(context.messageType())) {
            log.debug("PSS bank webhook not required for {} process={} tx={}",
                    context.messageType(), context.process(),
                    context.txId() == null ? context.originalTxId() : context.txId());
            return false;
        }
        if (!webhookEnabled) {
            log.debug("PSS bank webhook disabled, skip {} for tx={}",
                    context.messageType(), context.txId() == null ? context.originalTxId() : context.txId());
            return false;
        }

        String process = outboundProcess(context.messageType());
        String receiverId = outboundReceiver(context);
        try {
            PssApiResponse response = bankWebhookApi.sendMessage(
                    message.toPrettyString(),
                    PssConstants.Core.PSS_BIC,
                    process,
                    receiverId,
                    blankToNull(authorization),
                    blankToNull(signature)
            );
            log.info("PSS bank webhook sent process={} receiver={} status={}",
                    process, receiverId, response.responseStatus().code());
            return true;
        } catch (RuntimeException e) {
            log.warn("PSS bank webhook failed process={} receiver={} messageType={} tx={} error={}",
                    process, receiverId, context.messageType(),
                    context.txId() == null ? context.originalTxId() : context.txId(), e.toString());
            log.debug("PSS bank webhook failure detail", e);
            return false;
        }
    }

    private String outboundProcess(PssMessageType messageType) {
        return switch (messageType) {
            case TRANSFER, TRANSACTION_INQUIRY -> PssConstants.Process.NOTIFY;
            case REFUND -> PssConstants.Process.NOTIFY_REFUND;
            case TRANSACTION_COPY -> PssConstants.Process.NOTIFY_TRANSACTION_COPY;
            default -> throw new IllegalArgumentException("Webhook is not required for " + messageType);
        };
    }

    private String outboundReceiver(PssMessageContext context) {
        return context.senderId();
    }

    private boolean requiresWebhook(PssMessageType messageType) {
        return switch (messageType) {
            case TRANSFER, REFUND, TRANSACTION_INQUIRY, TRANSACTION_COPY -> true;
            case ACCOUNT_INQUIRY, TRANSFER_STATUS_NOTIFY, REFUND_STATUS_NOTIFY,
                 TRANSACTION_INQUIRY_STATUS_NOTIFY -> false;
        };
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
