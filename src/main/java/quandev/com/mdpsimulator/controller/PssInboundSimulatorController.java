package quandev.com.mdpsimulator.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import quandev.com.mdpsimulator.dto.PssInboundSimulationResponse;
import quandev.com.mdpsimulator.service.PssInboundSimulatorService;

import java.math.BigDecimal;

@RestController
@RequiredArgsConstructor
@RequestMapping("/simulator/inbound")
public class PssInboundSimulatorController {

    private final PssInboundSimulatorService simulatorService;

    @PostMapping("/inquiry")
    public ResponseEntity<PssInboundSimulationResponse> inquiry(
            @RequestParam(required = false) String acc,
            @RequestParam(required = false) String senderId,
            @RequestParam(required = false) String receiverId) {
        return ResponseEntity.ok(simulatorService.inquiry(acc, senderId, receiverId));
    }

    @PostMapping({"/transfer", "/transferMoney"})
    public ResponseEntity<PssInboundSimulationResponse> transfer(
            @RequestParam(required = false) String accountNumber,
            @RequestParam(required = false) String debtorAccount,
            @RequestParam(required = false) BigDecimal amount,
            @RequestParam(required = false) String senderId,
            @RequestParam(required = false) String receiverId) {
        return ResponseEntity.ok(simulatorService.transfer(accountNumber, debtorAccount, amount, senderId, receiverId));
    }

    @PostMapping({"/refund", "/returnMoney"})
    public ResponseEntity<PssInboundSimulationResponse> refund(
            @RequestParam(required = false) String originalTxId,
            @RequestParam(required = false) BigDecimal amount,
            @RequestParam(required = false) String senderId,
            @RequestParam(required = false) String receiverId) {
        return ResponseEntity.ok(simulatorService.refund(originalTxId, amount, senderId, receiverId));
    }

    @PostMapping("/transaction-inquiry")
    public ResponseEntity<PssInboundSimulationResponse> transactionInquiry(
            @RequestParam(required = false) String originalTxId,
            @RequestParam(required = false) String senderId,
            @RequestParam(required = false) String receiverId) {
        return ResponseEntity.ok(simulatorService.transactionInquiry(originalTxId, senderId, receiverId));
    }

    @PostMapping("/transaction-copy")
    public ResponseEntity<PssInboundSimulationResponse> transactionCopy(
            @RequestParam(required = false) String originalTxId,
            @RequestParam(required = false) String senderId,
            @RequestParam(required = false) String receiverId) {
        return ResponseEntity.ok(simulatorService.transactionCopy(originalTxId, senderId, receiverId));
    }
}
