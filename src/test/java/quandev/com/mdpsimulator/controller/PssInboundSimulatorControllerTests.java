package quandev.com.mdpsimulator.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import quandev.com.mdpsimulator.repository.PssFundTransferRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:mdpsim-inbound-simulator;MODE=PostgreSQL;DATABASE_TO_UPPER=false",
        "pss.bank.webhook.enabled=false"
})
@AutoConfigureMockMvc
class PssInboundSimulatorControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PssFundTransferRepository fundTransferRepository;

    @Test
    void transferMoneyAliasBuildsAndSendsPacs008Inbound() throws Exception {
        long existingTransferCount = fundTransferRepository.count();

        mockMvc.perform(post("/simulator/inbound/transferMoney")
                        .param("accountNumber", "1877636388888"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.process").value("transfer"))
                .andExpect(jsonPath("$.msgDefIdr").value("pacs.008.001.13"))
                .andExpect(jsonPath("$.apiResponse.responseStatus.code").value("OK"))
                .andExpect(jsonPath("$.txId").isNotEmpty())
                .andExpect(jsonPath("$.message.Document.FIToFICstmrCdtTrf.CdtTrfTxInf[0].PmtId.TxId")
                        .isNotEmpty());

        assertThat(fundTransferRepository.count()).isEqualTo(existingTransferCount + 1);
    }

    @Test
    void returnMoneyUsesLatestTransferWhenOriginalTxIdIsOmitted() throws Exception {
        mockMvc.perform(post("/simulator/inbound/transfer")
                        .param("accountNumber", "1877636388888"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.apiResponse.responseStatus.code").value("OK"));

        mockMvc.perform(post("/simulator/inbound/returnMoney"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.process").value("refund"))
                .andExpect(jsonPath("$.msgDefIdr").value("pacs.004.001.14"))
                .andExpect(jsonPath("$.apiResponse.responseStatus.code").value("OK"))
                .andExpect(jsonPath("$.originalTxId").isNotEmpty());
    }

    @Test
    void transactionInquiryAndCopyUseLatestTransferWhenOriginalTxIdIsOmitted() throws Exception {
        mockMvc.perform(post("/simulator/inbound/transfer")
                        .param("accountNumber", "1877636388888"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.apiResponse.responseStatus.code").value("OK"));

        mockMvc.perform(post("/simulator/inbound/transaction-inquiry"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.process").value("transaction-inquiry"))
                .andExpect(jsonPath("$.msgDefIdr").value("pacs.028.001.06"))
                .andExpect(jsonPath("$.apiResponse.responseStatus.code").value("OK"));

        mockMvc.perform(post("/simulator/inbound/transaction-copy"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.process").value("transaction-copy"))
                .andExpect(jsonPath("$.msgDefIdr").value("camt.033.001.07"))
                .andExpect(jsonPath("$.apiResponse.responseStatus.code").value("OK"));
    }

    @Test
    void inquiryBuildsAndSendsCamt003Inbound() throws Exception {
        mockMvc.perform(post("/simulator/inbound/inquiry")
                        .param("acc", "1877636388888"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.process").value("inquiry"))
                .andExpect(jsonPath("$.msgDefIdr").value("camt.003.001.08"))
                .andExpect(jsonPath("$.apiResponse.responseStatus.code").value("OK"));
    }
}
