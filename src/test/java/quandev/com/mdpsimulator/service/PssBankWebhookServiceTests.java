package quandev.com.mdpsimulator.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import quandev.com.mdpsimulator.api.PssBankWebhookApi;
import quandev.com.mdpsimulator.constant.PssConstants;
import quandev.com.mdpsimulator.dto.PssApiResponse;
import quandev.com.mdpsimulator.dto.PssMessageContext;
import quandev.com.mdpsimulator.pss.PssMessageType;
import quandev.com.mdpsimulator.util.JsonUtils;
import tools.jackson.databind.JsonNode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PssBankWebhookServiceTests {

    @Mock
    private PssBankWebhookApi webhookApi;

    private PssBankWebhookService webhookService;

    @BeforeEach
    void setUp() {
        webhookService = new PssBankWebhookService(webhookApi);
        ReflectionTestUtils.setField(webhookService, "webhookEnabled", true);
        ReflectionTestUtils.setField(webhookService, "authorization", "Bearer test");
        ReflectionTestUtils.setField(webhookService, "signature", "sig-test");
    }

    @Test
    void sendsTransferWebhookToNotifyProcess() {
        stubSuccess();

        boolean sent = webhookService.send(context(PssMessageType.TRANSFER, "HVBKVNVX", "SGTTVNVX"), payload());

        assertThat(sent).isTrue();
        verify(webhookApi).sendMessage(any(), eq(PssConstants.Core.PSS_BIC),
                eq(PssConstants.Process.NOTIFY), eq("HVBKVNVX"),
                eq("Bearer test"), eq("sig-test"));
    }

    @Test
    void sendsRefundWebhookToNotifyRefundProcess() {
        stubSuccess();

        boolean sent = webhookService.send(context(PssMessageType.REFUND, "HVBKVNVX", "SGTTVNVX"), payload());

        assertThat(sent).isTrue();
        verify(webhookApi).sendMessage(any(), eq(PssConstants.Core.PSS_BIC),
                eq(PssConstants.Process.NOTIFY_REFUND), eq("HVBKVNVX"),
                eq("Bearer test"), eq("sig-test"));
    }

    @Test
    void sendsTransactionInquiryWebhookToNotifyProcess() {
        stubSuccess();

        boolean sent = webhookService.send(context(PssMessageType.TRANSACTION_INQUIRY, "HVBKVNVX", "SGTTVNVX"),
                payload());

        assertThat(sent).isTrue();
        verify(webhookApi).sendMessage(any(), eq(PssConstants.Core.PSS_BIC),
                eq(PssConstants.Process.NOTIFY), eq("HVBKVNVX"),
                eq("Bearer test"), eq("sig-test"));
    }

    @Test
    void sendsTransactionCopyWebhookToNotifyTransactionCopyProcess() {
        stubSuccess();

        boolean sent = webhookService.send(context(PssMessageType.TRANSACTION_COPY, "HVBKVNVX", "SGTTVNVX"),
                payload());

        assertThat(sent).isTrue();
        verify(webhookApi).sendMessage(any(), eq(PssConstants.Core.PSS_BIC),
                eq(PssConstants.Process.NOTIFY_TRANSACTION_COPY), eq("HVBKVNVX"),
                eq("Bearer test"), eq("sig-test"));
    }

    @Test
    void skipsSyncOnlyAndInboundStatusMessages() {
        boolean inquirySent = webhookService.send(context(PssMessageType.ACCOUNT_INQUIRY,
                "SGTTVNVX", "HVBKVNVX"), payload());
        boolean transferSent = webhookService.send(context(PssMessageType.TRANSFER_STATUS_NOTIFY,
                "SGTTVNVX", "HVBKVNVX"), payload());
        boolean refundSent = webhookService.send(context(PssMessageType.REFUND_STATUS_NOTIFY,
                "SGTTVNVX", "HVBKVNVX"), payload());
        boolean transactionInquirySent = webhookService.send(context(PssMessageType.TRANSACTION_INQUIRY_STATUS_NOTIFY,
                "SGTTVNVX", "HVBKVNVX"), payload());

        assertThat(inquirySent).isFalse();
        assertThat(transferSent).isFalse();
        assertThat(refundSent).isFalse();
        assertThat(transactionInquirySent).isFalse();
        verify(webhookApi, never()).sendMessage(any(), any(), any(), any(), any(), any());
    }

    @Test
    void returnsFalseWhenWebhookCallFails() {
        doThrow(new IllegalStateException("bank down"))
                .when(webhookApi).sendMessage(any(), any(), any(), any(), any(), any());

        boolean sent = webhookService.send(context(PssMessageType.TRANSFER, "HVBKVNVX", "SGTTVNVX"), payload());

        assertThat(sent).isFalse();
    }

    private PssMessageContext context(PssMessageType type, String senderId, String receiverId) {
        return new PssMessageContext(
                senderId,
                receiverId,
                type.process(),
                type.messageDefinition(),
                "BIZ-" + type.name(),
                "MSG-" + type.name(),
                "ORIGINAL-MSG",
                PssConstants.MessageDefinition.PACS_008,
                "TX-" + type.name(),
                "ORIGINAL-TX",
                PssConstants.TransactionStatus.ACCEPTED,
                null,
                null,
                null,
                null,
                null,
                PssConstants.Core.DEFAULT_CURRENCY,
                payload(),
                type
        );
    }

    private JsonNode payload() {
        return JsonUtils.createObjectNode();
    }

    private void stubSuccess() {
        when(webhookApi.sendMessage(any(), any(), any(), any(), any(), any()))
                .thenReturn(PssApiResponse.success("MSG-OK", PssConstants.Core.PSS_BIC,
                        "HVBKVNVX", PssConstants.Process.NOTIFY));
    }
}
