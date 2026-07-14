package quandev.com.mdpsimulator.pss;

import quandev.com.mdpsimulator.constant.PssConstants;

import java.util.Arrays;
import java.util.Optional;

public enum PssMessageType {
    ACCOUNT_INQUIRY(PssConstants.Process.INQUIRY, PssConstants.MessageDefinition.CAMT_003),
    TRANSFER(PssConstants.Process.TRANSFER, PssConstants.MessageDefinition.PACS_008),
    TRANSFER_STATUS_NOTIFY(PssConstants.Process.NOTIFY, PssConstants.MessageDefinition.PACS_002),
    REFUND(PssConstants.Process.REFUND, PssConstants.MessageDefinition.PACS_004),
    REFUND_STATUS_NOTIFY(PssConstants.Process.NOTIFY_REFUND, PssConstants.MessageDefinition.PACS_002),
    TRANSACTION_INQUIRY(PssConstants.Process.TRANSACTION_INQUIRY, PssConstants.MessageDefinition.PACS_028),
    TRANSACTION_INQUIRY_STATUS_NOTIFY(PssConstants.Process.NOTIFY_TRANSACTION_INQUIRY, PssConstants.MessageDefinition.PACS_002),
    TRANSACTION_COPY(PssConstants.Process.TRANSACTION_COPY, PssConstants.MessageDefinition.CAMT_033);

    private final String process;
    private final String messageDefinition;

    PssMessageType(String process, String messageDefinition) {
        this.process = process;
        this.messageDefinition = messageDefinition;
    }

    public String process() {
        return process;
    }

    public String messageDefinition() {
        return messageDefinition;
    }

    public static Optional<PssMessageType> fromProcessAndMessageDefinition(String process, String messageDefinition) {
        return Arrays.stream(values())
                .filter(type -> type.process.equals(process) && type.messageDefinition.equals(messageDefinition))
                .findFirst();
    }
}
