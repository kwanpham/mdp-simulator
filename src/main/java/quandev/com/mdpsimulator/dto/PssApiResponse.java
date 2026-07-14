package quandev.com.mdpsimulator.dto;

import quandev.com.mdpsimulator.constant.PssConstants;

import java.time.Instant;
import java.util.UUID;

public record PssApiResponse(HeaderResponse headerResponse, ResponseStatus responseStatus) {

    public static PssApiResponse success(String messageId, String from, String to, String process) {
        return of(messageId, from, to, process, PssConstants.ResponseStatus.OK, PssConstants.ResponseStatus.SUCCESS);
    }

    public static PssApiResponse error(String messageId, String from, String to, String process,
                                       String code, String message) {
        return of(messageId, from, to, process, code, message);
    }

    private static PssApiResponse of(String messageId, String from, String to, String process,
                                     String code, String message) {
        String resolvedMessageId = messageId == null || messageId.isBlank()
                ? UUID.randomUUID().toString().replace("-", "")
                : messageId;
        return new PssApiResponse(
                new HeaderResponse(resolvedMessageId, Instant.now().toString(), from, to, process),
                new ResponseStatus(code, message)
        );
    }

    public record HeaderResponse(String messageId, String createDate, String from, String to, String process) {
    }

    public record ResponseStatus(String code, String message) {
    }
}
