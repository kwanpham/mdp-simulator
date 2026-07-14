package quandev.com.mdpsimulator.api;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import quandev.com.mdpsimulator.dto.PssApiResponse;

@FeignClient(name = "PssBankWebhookApi", url = "${pss.bank.webhook.base-url:${pss.bank.url:http://localhost:8086}}")
public interface PssBankWebhookApi {

    @PutMapping(
            value = "/incoming/v2/{senderId}/{process}/{receiverId}",
            consumes = "application/json",
            produces = "application/json"
    )
    PssApiResponse sendMessage(@RequestBody String jsonBody,
                               @PathVariable String senderId,
                               @PathVariable String process,
                               @PathVariable String receiverId,
                               @RequestHeader(value = "Authorization", required = false) String authorization,
                               @RequestHeader(value = "Signature", required = false) String signature);
}
