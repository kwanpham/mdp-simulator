package quandev.com.mdpsimulator.constant;

import java.util.Map;
import java.util.Set;

public final class PssConstants {

    public static final class Core {
        public static final String PSS_BIC = "VPSSVNVX";
        public static final String SERVICE_A2A = "A2A";
        public static final String DEFAULT_CURRENCY = "VND";
        public static final String DEFAULT_MARKET_PRACTICE = "Zone02";
        public static final int DEFAULT_TIMEOUT_SECONDS = 15;

        private Core() {
        }
    }

    public static final class Api {
        public static final String INCOMING_BASE_PATH = "/incoming/v2";
        public static final String HEADER_SIGNATURE = "Signature";
        public static final String HEADER_AUTHORIZATION = "Authorization";
        public static final String CONTENT_TYPE_JSON = "application/json";

        private Api() {
        }
    }

    public static final class Process {
        public static final String INQUIRY = "inquiry";
        public static final String TRANSFER = "transfer";
        public static final String NOTIFY = "notify";
        public static final String REFUND = "refund";
        public static final String NOTIFY_REFUND = "notify-refund";
        public static final String TRANSACTION_INQUIRY = "transaction-inquiry";
        public static final String NOTIFY_TRANSACTION_INQUIRY = "notify-transaction-inquiry";
        public static final String TRANSACTION_COPY = "transaction-copy";
        public static final String NOTIFY_TRANSACTION_COPY = "notify-transaction-copy";

        private Process() {
        }
    }

    public static final class MessageDefinition {
        public static final String CAMT_003 = "camt.003.001.08";
        public static final String CAMT_004 = "camt.004.001.10";
        public static final String CAMT_025 = "camt.025.001.09";
        public static final String PACS_002 = "pacs.002.001.15";
        public static final String PACS_004 = "pacs.004.001.14";
        public static final String PACS_008 = "pacs.008.001.13";
        public static final String PACS_028 = "pacs.028.001.06";
        public static final String CAMT_033 = "camt.033.001.07";
        public static final String CAMT_034 = "camt.034.001.07";

        private MessageDefinition() {
        }
    }

    public static final class MessagePrefix {
        public static final String BUSINESS_MESSAGE = "0200";
        public static final String ACCOUNT_INQUIRY = "CA03";
        public static final String ACCOUNT_INQUIRY_RESPONSE = "CA04";
        public static final String ACK = "CA25";
        public static final String PAYMENT_STATUS = "PA02";
        public static final String REFUND = "PA04";
        public static final String PAYMENT = "PA08";
        public static final String TRANSACTION_INQUIRY = "PA28";
        public static final String TRANSACTION_COPY = "CA33";
        public static final String TRANSACTION_COPY_RESPONSE = "CA34";

        private MessagePrefix() {
        }
    }

    public static final class TransactionStatus {
        public static final String ACCEPTED = "ACPT";
        public static final String REJECTED = "RJCT";
        public static final String DENIED = "DNID";
        public static final String TIMEOUT = "TOUT";
        public static final String EXPIRED = "EXPR";

        private TransactionStatus() {
        }
    }

    public static final class ResponseStatus {
        public static final String OK = "OK";
        public static final String SUCCESS = "success";

        private ResponseStatus() {
        }
    }

    public static final class ErrorCode {
        public static final String DUPLICATE_MESSAGE_ID = "ERR-0004";
        public static final String INVALID_BIC = "ERR-0009";
        public static final String MEMBER_LIMIT_EXCEEDED = "ERR-0016";
        public static final String GATEWAY_TIMEOUT = "ERR-0029";
        public static final String INTERNAL_SYSTEM_ERROR = "ERR-0031";
        public static final String TRANSACTION_NOT_FOUND = "ERR-0034";
        public static final String FORMAT_INVALID = "ERR-0035";
        public static final String TRANSACTION_EXPIRED = "ERR-0047";
        public static final String ROUTING_RULE_NOT_FOUND = "ERR-0048";
        public static final String INVALID_ACCOUNT_NUMBER = "ERR-1001";
        public static final String CLOSED_ACCOUNT_NUMBER = "ERR-1002";
        public static final String INVALID_ACCOUNT_CURRENCY = "ERR-1003";
        public static final String ORIGINAL_TRANSACTION_NOT_FOUND = "ERR-1004";
        public static final String INVALID_AMOUNT = "ERR-1007";

        private ErrorCode() {
        }
    }

    public static final class ErrorMessage {
        public static final String DUPLICATE_MESSAGE_ID = "Message Identification is not unique";
        public static final String FORMAT_INVALID = "Format invalid";
        public static final String INVALID_BIC = "BIC is invalid";
        public static final String INVALID_ACCOUNT_NUMBER = "Account number is invalid or missing";
        public static final String INVALID_ACCOUNT_CURRENCY = "Transaction currency is invalid or missing";
        public static final String ORIGINAL_TRANSACTION_NOT_FOUND = "Original payment never received.";
        public static final String INVALID_AMOUNT = "Amount is invalid or missing";
        public static final String NO_RESPONSE_FROM_RECEIVER = "No response from receiver";
        public static final String TRANSACTION_EXPIRED = "Transaction is expired";
        public static final String INTERNAL_SYSTEM_ERROR = "Internal System Error";

        private ErrorMessage() {
        }
    }

    public static final class SampleData {
        public static final Set<String> VALID_MEMBER_BICS = Set.of(
                Core.PSS_BIC,
                "SGTTVNVX",
                "HVBKVNVX",
                "SCBLVNVX",
                "VTCBVNVX",
                "NAMAVNVX",
                "HSBCVNVX",
                "ABBKVNVX",
                "KLBKVNVX",
                "VBAAVNVX"
        );

        public static final Map<String, String> VALID_ACCOUNTS = Map.of(
                "1877636388888", "AUTO DAO DUC N",
                "1223322233", "NGUYEN THI H1",
                "1223322273", "CUSTOMER SCB",
                "88888888", "TKTT 905014902200588",
                "99010002", "HOANG V AGB",
                "000008861300001", "CUSTOMER 0088613"
        );

        public static final String INVALID_ACCOUNT = "18000000000001";

        private SampleData() {
        }
    }

    private PssConstants() {
    }
}
