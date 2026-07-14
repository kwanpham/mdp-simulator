package quandev.com.mdpsimulator.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import quandev.com.mdpsimulator.constant.PssConstants;
import quandev.com.mdpsimulator.dto.PssApiResponse;
import quandev.com.mdpsimulator.exception.PssBusinessException;
import quandev.com.mdpsimulator.service.PssIncomingService;

@Slf4j
@RestController
@RequiredArgsConstructor
public class PssIncomingController {

    private final PssIncomingService incomingService;

    @PostMapping(PssConstants.Api.INCOMING_BASE_PATH + "/{senderId}/{process}/{receiverId}")
    public ResponseEntity<PssApiResponse> receivePost(@PathVariable String senderId,
                                                      @PathVariable String process,
                                                      @PathVariable String receiverId,
                                                      @RequestBody String body,
                                                      @RequestHeader(value = PssConstants.Api.HEADER_SIGNATURE, required = false) String signature,
                                                      @RequestHeader(value = PssConstants.Api.HEADER_AUTHORIZATION, required = false) String authorization) {
        return receive(senderId, process, receiverId, body, signature, authorization);
    }

    @PutMapping(PssConstants.Api.INCOMING_BASE_PATH + "/{senderId}/{process}/{receiverId}")
    public ResponseEntity<PssApiResponse> receivePut(@PathVariable String senderId,
                                                     @PathVariable String process,
                                                     @PathVariable String receiverId,
                                                     @RequestBody String body,
                                                     @RequestHeader(value = PssConstants.Api.HEADER_SIGNATURE, required = false) String signature,
                                                     @RequestHeader(value = PssConstants.Api.HEADER_AUTHORIZATION, required = false) String authorization) {
        return receive(senderId, process, receiverId, body, signature, authorization);
    }

    private ResponseEntity<PssApiResponse> receive(String senderId, String process, String receiverId,
                                                   String body, String signature, String authorization) {
        try {
            return ResponseEntity.ok(incomingService.receive(senderId, process, receiverId,
                    body, signature, authorization));
        } catch (PssBusinessException e) {
            log.warn("PSS request rejected sender={} process={} receiver={} code={} message={}",
                    senderId, process, receiverId, e.getCode(), e.getMessage());
            return ResponseEntity.ok(PssApiResponse.error(null, PssConstants.Core.PSS_BIC,
                    senderId, process, e.getCode(), e.getMessage()));
        } catch (Exception e) {
            log.error("PSS request failed sender={} process={} receiver={}", senderId, process, receiverId, e);
            return ResponseEntity.ok(PssApiResponse.error(null, PssConstants.Core.PSS_BIC,
                    senderId, process, PssConstants.ErrorCode.INTERNAL_SYSTEM_ERROR,
                    PssConstants.ErrorMessage.INTERNAL_SYSTEM_ERROR));
        }
    }
}
