package quandev.com.mdpsimulator.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import quandev.com.mdpsimulator.constant.PssConstants;
import quandev.com.mdpsimulator.dto.PssApiResponse;
import quandev.com.mdpsimulator.dto.PssMessageContext;
import quandev.com.mdpsimulator.entity.PssFundTransferEntity;
import quandev.com.mdpsimulator.entity.PssMessageLogEntity;
import quandev.com.mdpsimulator.entity.PssRefundEntity;
import quandev.com.mdpsimulator.exception.PssBusinessException;
import quandev.com.mdpsimulator.pss.PssIso20022MessageBuilder;
import quandev.com.mdpsimulator.pss.PssMessageParser;
import quandev.com.mdpsimulator.repository.PssFundTransferRepository;
import quandev.com.mdpsimulator.repository.PssMessageLogRepository;
import quandev.com.mdpsimulator.repository.PssRefundRepository;
import quandev.com.mdpsimulator.util.JsonUtils;
import quandev.com.mdpsimulator.util.RefUtils;
import tools.jackson.databind.JsonNode;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class PssIncomingService {

    private final PssMessageParser messageParser;
    private final PssIso20022MessageBuilder messageBuilder;
    private final PssSampleAccountService accountService;
    private final PssFundTransferRepository fundTransferRepository;
    private final PssRefundRepository refundRepository;
    private final PssMessageLogRepository messageLogRepository;
    private final PssBankWebhookService bankWebhookService;

    @Transactional
    public PssApiResponse receive(String senderId, String process, String receiverId,
                                  String rawBody, String signature, String authorization) {
        PssMessageContext context = messageParser.parse(senderId, process, receiverId, rawBody);
        ensureUniqueMessage(context);
        logMessage(context, "INBOUND", rawBody, null, null);

        JsonNode simulatedResponse = switch (context.messageType()) {
            case ACCOUNT_INQUIRY -> handleInquiry(context);
            case TRANSFER -> handleTransfer(context);
            case TRANSFER_STATUS_NOTIFY -> handleTransferStatusNotify(context);
            case REFUND -> handleRefund(context);
            case REFUND_STATUS_NOTIFY -> handleRefundStatusNotify(context);
            case TRANSACTION_INQUIRY -> handleTransactionInquiry(context);
            case TRANSACTION_INQUIRY_STATUS_NOTIFY -> handleTransactionInquiryStatusNotify(context);
            case TRANSACTION_COPY -> handleTransactionCopy(context);
        };

        logMessage(context, "SIMULATED_OUTBOUND", simulatedResponse.toPrettyString(),
                PssConstants.ResponseStatus.OK, PssConstants.ResponseStatus.SUCCESS);
        bankWebhookService.send(context, simulatedResponse);
        return PssApiResponse.success(context.msgId(), PssConstants.Core.PSS_BIC, senderId, process);
    }

    private JsonNode handleInquiry(PssMessageContext context) {
        PssSampleAccountService.AccountDecision decision = accountService.decide(context.creditorAccount());
        return messageBuilder.buildCamt004(context, decision.accountName(),
                decision.transactionStatus(), decision.reasonDescription());
    }

    private JsonNode handleTransfer(PssMessageContext context) {
        if (fundTransferRepository.existsByBizMsgIdr(context.bizMsgIdr())
                || fundTransferRepository.existsByMsgId(context.msgId())
                || fundTransferRepository.existsByTxId(context.txId())) {
            throw new PssBusinessException(PssConstants.ErrorCode.DUPLICATE_MESSAGE_ID,
                    PssConstants.ErrorMessage.DUPLICATE_MESSAGE_ID);
        }

        PssSampleAccountService.AccountDecision decision = accountService.decide(context.creditorAccount());
        PssFundTransferEntity entity = new PssFundTransferEntity();
        entity.setBizMsgIdr(context.bizMsgIdr());
        entity.setMsgId(context.msgId());
        entity.setBizSvc(JsonUtils.getStringVal(context.rootNode(), "/AppHdr/BizSvc"));
        entity.setTxId(context.txId());
        entity.setEndToEndId(JsonUtils.getStringVal(context.rootNode(),
                "/Document/FIToFICstmrCdtTrf/CdtTrfTxInf/0/PmtId/EndToEndId"));
        entity.setInstrId(JsonUtils.getStringVal(context.rootNode(),
                "/Document/FIToFICstmrCdtTrf/CdtTrfTxInf/0/PmtId/InstrId"));
        entity.setAmount(context.amount());
        entity.setCurrency(context.currency());
        entity.setCreationDateTime(LocalDateTime.now());
        entity.setSettlementDate(LocalDate.now());
        entity.setDebtorName(JsonUtils.getStringVal(context.rootNode(),
                "/Document/FIToFICstmrCdtTrf/CdtTrfTxInf/0/Dbtr/Nm"));
        entity.setDebtorAccount(context.debtorAccount());
        entity.setDebtorAccType(JsonUtils.getStringVal(context.rootNode(),
                "/Document/FIToFICstmrCdtTrf/CdtTrfTxInf/0/DbtrAcct/Tp/Prtry"));
        entity.setDebtorAgentId(context.senderId());
        entity.setCreditorName(JsonUtils.getStringVal(context.rootNode(),
                "/Document/FIToFICstmrCdtTrf/CdtTrfTxInf/0/Cdtr/Nm"));
        entity.setCreditorAccount(context.creditorAccount());
        entity.setCreditorAccType(JsonUtils.getStringVal(context.rootNode(),
                "/Document/FIToFICstmrCdtTrf/CdtTrfTxInf/0/CdtrAcct/Tp/Prtry"));
        entity.setCreditorAgentId(context.receiverId());
        entity.setInstructionInfo(JsonUtils.getStringVal(context.rootNode(),
                "/Document/FIToFICstmrCdtTrf/CdtTrfTxInf/0/InstrForNxtAgt/0/InstrInf"));
        entity.setChargeBearer(JsonUtils.getStringVal(context.rootNode(),
                "/Document/FIToFICstmrCdtTrf/CdtTrfTxInf/0/ChrgBr"));
        entity.setTransactionStatus(decision.transactionStatus());
        entity.setReasonCode(decision.reasonCode());
        entity.setReasonDescription(decision.reasonDescription());
        entity.setTcnlRefId(RefUtils.nextTsIdStr());
        entity.setResponseDateTime(LocalDateTime.now());
        fundTransferRepository.save(entity);

        return messageBuilder.buildPacs002(context, decision.transactionStatus(),
                decision.reasonCode(), decision.reasonDescription());
    }

    private JsonNode handleRefund(PssMessageContext context) {
        if (refundRepository.existsByRtrId(context.txId())) {
            throw new PssBusinessException(PssConstants.ErrorCode.DUPLICATE_MESSAGE_ID,
                    PssConstants.ErrorMessage.DUPLICATE_MESSAGE_ID);
        }
        PssFundTransferEntity original = fundTransferRepository.findByTxId(context.originalTxId())
                .orElseThrow(() -> new PssBusinessException(PssConstants.ErrorCode.ORIGINAL_TRANSACTION_NOT_FOUND,
                        PssConstants.ErrorMessage.ORIGINAL_TRANSACTION_NOT_FOUND));

        PssRefundEntity refund = new PssRefundEntity();
        refund.setRtrId(context.txId());
        refund.setBizMsgIdr(context.bizMsgIdr());
        refund.setMsgId(context.msgId());
        refund.setOriginalTxId(context.originalTxId());
        refund.setAmount(context.amount());
        refund.setCurrency(context.currency());
        refund.setTransactionStatus(original.getTransactionStatus());
        refund.setReasonCode(original.getReasonCode());
        refund.setReasonDescription(original.getReasonDescription());
        refund.setCreationDateTime(LocalDateTime.now());
        refundRepository.save(refund);

        return messageBuilder.buildPacs002(context, original.getTransactionStatus(),
                original.getReasonCode(), original.getReasonDescription());
    }

    private JsonNode handleTransferStatusNotify(PssMessageContext context) {
        PssFundTransferEntity transfer = findTransferByOriginalReference(context);
        transfer.setTransactionStatus(context.transactionStatus());
        transfer.setReasonCode(blankToNull(context.reasonCode()));
        transfer.setReasonDescription(blankToNull(context.reasonDescription()));
        transfer.setResponseDateTime(LocalDateTime.now());
        fundTransferRepository.save(transfer);
        return messageBuilder.buildPacs002StatusNotify(context);
    }

    private JsonNode handleRefundStatusNotify(PssMessageContext context) {
        PssRefundEntity refund = findRefundByOriginalReference(context);
        refund.setTransactionStatus(context.transactionStatus());
        refund.setReasonCode(blankToNull(context.reasonCode()));
        refund.setReasonDescription(blankToNull(context.reasonDescription()));
        refund.setResponseDateTime(LocalDateTime.now());
        refundRepository.save(refund);
        return messageBuilder.buildPacs002StatusNotify(context);
    }

    private JsonNode handleTransactionInquiryStatusNotify(PssMessageContext context) {
        return messageBuilder.buildPacs002StatusNotify(context);
    }

    private JsonNode handleTransactionInquiry(PssMessageContext context) {
        PssFundTransferEntity transfer = fundTransferRepository.findByTxId(context.originalTxId())
                .orElseThrow(() -> new PssBusinessException(PssConstants.ErrorCode.TRANSACTION_NOT_FOUND,
                        PssConstants.ErrorMessage.ORIGINAL_TRANSACTION_NOT_FOUND));
        return messageBuilder.buildPacs002FromTransfer(transfer);
    }

    private JsonNode handleTransactionCopy(PssMessageContext context) {
        PssMessageLogEntity originalLog = messageLogRepository
                .findFirstByTxIdAndDirectionOrderByCreatedAtDesc(context.originalTxId(), "INBOUND")
                .orElseThrow(() -> new PssBusinessException(PssConstants.ErrorCode.TRANSACTION_NOT_FOUND,
                        PssConstants.ErrorMessage.ORIGINAL_TRANSACTION_NOT_FOUND));
        JsonNode originalMessage = JsonUtils.toJsonNode(originalLog.getContent());
        return messageBuilder.buildCamt034Copy(context, originalMessage, originalLog.getMsgDefIdr());
    }

    private PssFundTransferEntity findTransferByOriginalReference(PssMessageContext context) {
        if (context.originalTxId() != null && !context.originalTxId().isBlank()) {
            return fundTransferRepository.findByTxId(context.originalTxId())
                    .orElseGet(() -> findTransferByOriginalMsgId(context));
        }
        return findTransferByOriginalMsgId(context);
    }

    private PssFundTransferEntity findTransferByOriginalMsgId(PssMessageContext context) {
        if (context.originalMsgId() != null && !context.originalMsgId().isBlank()) {
            return fundTransferRepository.findByMsgId(context.originalMsgId())
                    .orElseThrow(this::originalTransactionNotFound);
        }
        throw originalTransactionNotFound();
    }

    private PssRefundEntity findRefundByOriginalReference(PssMessageContext context) {
        if (context.originalTxId() != null && !context.originalTxId().isBlank()) {
            return refundRepository.findByRtrId(context.originalTxId())
                    .orElseGet(() -> findRefundByOriginalMsgId(context));
        }
        return findRefundByOriginalMsgId(context);
    }

    private PssRefundEntity findRefundByOriginalMsgId(PssMessageContext context) {
        if (context.originalMsgId() != null && !context.originalMsgId().isBlank()) {
            return refundRepository.findByMsgId(context.originalMsgId())
                    .orElseThrow(this::originalTransactionNotFound);
        }
        throw originalTransactionNotFound();
    }

    private PssBusinessException originalTransactionNotFound() {
        return new PssBusinessException(PssConstants.ErrorCode.TRANSACTION_NOT_FOUND,
                PssConstants.ErrorMessage.ORIGINAL_TRANSACTION_NOT_FOUND);
    }

    private void ensureUniqueMessage(PssMessageContext context) {
        if (messageLogRepository.existsByBizMsgIdr(context.bizMsgIdr())
                || messageLogRepository.existsByMsgId(context.msgId())) {
            throw new PssBusinessException(PssConstants.ErrorCode.DUPLICATE_MESSAGE_ID,
                    PssConstants.ErrorMessage.DUPLICATE_MESSAGE_ID);
        }
    }

    private void logMessage(PssMessageContext context, String direction, String content,
                            String statusCode, String statusMessage) {
        PssMessageLogEntity log = new PssMessageLogEntity();
        log.setBizMsgIdr(context.bizMsgIdr());
        log.setMsgId(context.msgId());
        log.setTxId(context.txId() == null ? context.originalTxId() : context.txId());
        log.setMsgDefIdr(context.msgDefIdr());
        log.setProcess(context.process());
        log.setSenderId(context.senderId());
        log.setReceiverId(context.receiverId());
        log.setDirection(direction);
        log.setStatusCode(statusCode);
        log.setStatusMessage(statusMessage);
        log.setContent(content);
        log.setCreatedAt(LocalDateTime.now());
        messageLogRepository.save(log);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
