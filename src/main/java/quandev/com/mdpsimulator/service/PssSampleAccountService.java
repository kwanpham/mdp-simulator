package quandev.com.mdpsimulator.service;

import jakarta.annotation.PostConstruct;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import quandev.com.mdpsimulator.constant.PssConstants;
import quandev.com.mdpsimulator.dto.OutboundAccountDto;
import quandev.com.mdpsimulator.util.JsonUtils;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class PssSampleAccountService {

    private final List<OutboundAccountDto> outboundAccounts = new ArrayList<>();

    @PostConstruct
    void loadOutboundAccounts() {
        try {
            ClassPathResource resource = new ClassPathResource("outboundAcc.json");
            if (resource.exists()) {
                String content = resource.getContentAsString(StandardCharsets.UTF_8);
                outboundAccounts.addAll(JsonUtils.jsonStringArrayToList(content, OutboundAccountDto.class));
            }
        } catch (Exception ignored) {
            outboundAccounts.clear();
        }
    }

    public AccountDecision decide(String account) {
        Optional<OutboundAccountDto> outbound = outboundAccounts.stream()
                .filter(item -> account != null && account.equals(item.getAccount()))
                .findFirst();
        if (outbound.isPresent()) {
            OutboundAccountDto dto = outbound.get();
            String detailCode = normalizeDetailCode(dto.getDe039());
            if ("ACSP".equalsIgnoreCase(dto.getSettlementStatus()) && isSuccessCode(detailCode)) {
                return new AccountDecision(PssConstants.TransactionStatus.ACCEPTED, null, "Accepted for processing",
                        dto.getName());
            }
            return new AccountDecision(transactionStatus(detailCode),
                    detailCode,
                    reasonDescription(detailCode),
                    dto.getName());
        }

        String name = PssConstants.SampleData.VALID_ACCOUNTS.get(account);
        if (name != null) {
            return new AccountDecision(PssConstants.TransactionStatus.ACCEPTED, null,
                    "Accepted for processing", name);
        }
        return new AccountDecision(PssConstants.TransactionStatus.REJECTED,
                PssConstants.ErrorCode.INVALID_ACCOUNT_NUMBER,
                PssConstants.ErrorMessage.INVALID_ACCOUNT_NUMBER,
                "");
    }

    public record AccountDecision(String transactionStatus, String reasonCode,
                                  String reasonDescription, String accountName) {
    }

    private boolean isSuccessCode(String detailCode) {
        return detailCode == null || detailCode.isBlank()
                || "00".equals(detailCode)
                || PssConstants.ResponseStatus.OK.equalsIgnoreCase(detailCode);
    }

    private String normalizeDetailCode(String de039) {
        if (de039 == null || de039.isBlank()) {
            return "00";
        }
        return switch (de039) {
            case "68" -> PssConstants.ErrorCode.GATEWAY_TIMEOUT;
            case "96" -> PssConstants.ErrorCode.INTERNAL_SYSTEM_ERROR;
            default -> de039;
        };
    }

    private String transactionStatus(String detailCode) {
        if (PssConstants.ErrorCode.GATEWAY_TIMEOUT.equals(detailCode)) {
            return PssConstants.TransactionStatus.TIMEOUT;
        }
        return PssConstants.TransactionStatus.REJECTED;
    }

    private String reasonDescription(String detailCode) {
        return switch (detailCode) {
            case PssConstants.ErrorCode.GATEWAY_TIMEOUT -> PssConstants.ErrorMessage.NO_RESPONSE_FROM_RECEIVER;
            case PssConstants.ErrorCode.INTERNAL_SYSTEM_ERROR -> PssConstants.ErrorMessage.INTERNAL_SYSTEM_ERROR;
            case PssConstants.ErrorCode.INVALID_ACCOUNT_CURRENCY -> PssConstants.ErrorMessage.INVALID_ACCOUNT_CURRENCY;
            case PssConstants.ErrorCode.ORIGINAL_TRANSACTION_NOT_FOUND ->
                    PssConstants.ErrorMessage.ORIGINAL_TRANSACTION_NOT_FOUND;
            case PssConstants.ErrorCode.INVALID_AMOUNT -> PssConstants.ErrorMessage.INVALID_AMOUNT;
            case PssConstants.ErrorCode.INVALID_ACCOUNT_NUMBER -> PssConstants.ErrorMessage.INVALID_ACCOUNT_NUMBER;
            default -> PssConstants.ErrorMessage.INVALID_ACCOUNT_NUMBER;
        };
    }
}
