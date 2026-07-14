package quandev.com.mdpsimulator.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import quandev.com.mdpsimulator.repository.PssFundTransferRepository;
import quandev.com.mdpsimulator.repository.PssRefundRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:mdpsim-controller;MODE=PostgreSQL;DATABASE_TO_UPPER=false",
        "pss.bank.webhook.enabled=false"
})
@AutoConfigureMockMvc
class PssIncomingControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PssFundTransferRepository fundTransferRepository;

    @Autowired
    private PssRefundRepository refundRepository;

    @Test
    void transferPacs008ReturnsSuccess() throws Exception {
        mockMvc.perform(put("/incoming/v2/HVBKVNVX/transfer/SGTTVNVX")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pacs008(suffix(), "1223322233", "1877636388888")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.responseStatus.code").value("OK"))
                .andExpect(jsonPath("$.responseStatus.message").value("success"));
    }

    @Test
    void processAndMessageMismatchReturnsFormatError() throws Exception {
        mockMvc.perform(put("/incoming/v2/HVBKVNVX/refund/SGTTVNVX")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pacs008(suffix(), "1223322233", "1877636388888")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.responseStatus.code").value("ERR-0035"));
    }

    @Test
    void duplicateTransferTxIdReturnsDuplicateError() throws Exception {
        String body = pacs008(suffix(), "1223322233", "1877636388888");
        mockMvc.perform(put("/incoming/v2/HVBKVNVX/transfer/SGTTVNVX")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.responseStatus.code").value("OK"));

        mockMvc.perform(put("/incoming/v2/HVBKVNVX/transfer/SGTTVNVX")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.responseStatus.code").value("ERR-0004"));
    }

    @Test
    void transferUsesOutboundAccountTimeoutDetailCode() throws Exception {
        String transferSuffix = suffix();

        mockMvc.perform(put("/incoming/v2/HVBKVNVX/transfer/SGTTVNVX")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pacs008(transferSuffix, "1223322233", "0129837244")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.responseStatus.code").value("OK"));

        assertThat(fundTransferRepository.findByTxId("TX" + transferSuffix))
                .get()
                .extracting("transactionStatus", "reasonCode", "reasonDescription")
                .containsExactly("TOUT", "ERR-0029", "No response from receiver");
    }

    @Test
    void transferUsesOutboundAccountInternalErrorDetailCode() throws Exception {
        String transferSuffix = suffix();

        mockMvc.perform(put("/incoming/v2/HVBKVNVX/transfer/SGTTVNVX")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pacs008(transferSuffix, "1223322233", "9129837296")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.responseStatus.code").value("OK"));

        assertThat(fundTransferRepository.findByTxId("TX" + transferSuffix))
                .get()
                .extracting("transactionStatus", "reasonCode", "reasonDescription")
                .containsExactly("RJCT", "ERR-0031", "Internal System Error");
    }

    @Test
    void inboundPacs002NotifyUpdatesTransferStatus() throws Exception {
        String originalSuffix = suffix();
        mockMvc.perform(put("/incoming/v2/HVBKVNVX/transfer/SGTTVNVX")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pacs008(originalSuffix, "1223322233", "1877636388888")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.responseStatus.code").value("OK"));

        mockMvc.perform(put("/incoming/v2/SGTTVNVX/notify/HVBKVNVX")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pacs002(suffix(),
                                "PA08HVBKVNVX20260714120000" + originalSuffix,
                                "pacs.008.001.13",
                                "TX" + originalSuffix,
                                "RJCT",
                                "ERR-1001")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.responseStatus.code").value("OK"))
                .andExpect(jsonPath("$.responseStatus.message").value("success"));

        assertThat(fundTransferRepository.findByTxId("TX" + originalSuffix))
                .get()
                .extracting("transactionStatus", "reasonCode")
                .containsExactly("RJCT", "ERR-1001");
    }

    @Test
    void inboundPacs002NotifyUnknownOriginalReturnsNotFound() throws Exception {
        mockMvc.perform(put("/incoming/v2/SGTTVNVX/notify/HVBKVNVX")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pacs002(suffix(),
                                "PA08HVBKVNVX20260714120000MISSING",
                                "pacs.008.001.13",
                                "TXMISSING",
                                "ACPT",
                                null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.responseStatus.code").value("ERR-0034"));
    }

    @Test
    void inboundPacs002NotifyRefundUpdatesRefundStatus() throws Exception {
        String originalSuffix = suffix();
        String refundSuffix = suffix();
        mockMvc.perform(put("/incoming/v2/HVBKVNVX/transfer/SGTTVNVX")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pacs008(originalSuffix, "1223322233", "1877636388888")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.responseStatus.code").value("OK"));

        mockMvc.perform(put("/incoming/v2/HVBKVNVX/refund/SGTTVNVX")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pacs004(refundSuffix, originalSuffix)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.responseStatus.code").value("OK"));

        mockMvc.perform(put("/incoming/v2/SGTTVNVX/notify-refund/HVBKVNVX")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pacs002(suffix(),
                                "PA04HVBKVNVX20260714120000" + refundSuffix,
                                "pacs.004.001.14",
                                "RT" + refundSuffix,
                                "ACPT",
                                null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.responseStatus.code").value("OK"));

        assertThat(refundRepository.findByRtrId("RT" + refundSuffix))
                .get()
                .extracting("transactionStatus")
                .isEqualTo("ACPT");
    }

    @Test
    void transferProcessWithPacs002ReturnsFormatError() throws Exception {
        mockMvc.perform(put("/incoming/v2/SGTTVNVX/transfer/HVBKVNVX")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pacs002(suffix(),
                                "PA08HVBKVNVX20260714120000ABCDEF",
                                "pacs.008.001.13",
                                "TXABCDEF",
                                "ACPT",
                                null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.responseStatus.code").value("ERR-0035"));
    }

    @Test
    void transactionCopyCamt033ReturnsSuccessWhenOriginalTransferExists() throws Exception {
        String suffix = suffix();
        mockMvc.perform(put("/incoming/v2/HVBKVNVX/transfer/SGTTVNVX")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pacs008(suffix, "1223322233", "1877636388888")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.responseStatus.code").value("OK"));

        mockMvc.perform(put("/incoming/v2/SGTTVNVX/transaction-copy/HVBKVNVX")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(camt033(suffix)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.responseStatus.code").value("OK"))
                .andExpect(jsonPath("$.responseStatus.message").value("success"));
    }

    private String pacs008(String suffix, String debtorAccount, String creditorAccount) {
        return """
                {
                  "AppHdr": {
                    "Fr": {"FIId": {"FinInstnId": {"ClrSysMmbId": {"MmbId": "HVBKVNVX"}}}},
                    "To": {"FIId": {"FinInstnId": {"ClrSysMmbId": {"MmbId": "SGTTVNVX"}}}},
                    "BizMsgIdr": "0200HVBKVNVX20260714120000%s",
                    "MsgDefIdr": "pacs.008.001.13",
                    "BizSvc": "A2A",
                    "CreDt": "2026-07-14T05:00:00Z"
                  },
                  "Document": {
                    "FIToFICstmrCdtTrf": {
                      "GrpHdr": {
                        "MsgId": "PA08HVBKVNVX20260714120000%s",
                        "CreDtTm": "2026-07-14T05:00:00Z"
                      },
                      "CdtTrfTxInf": [{
                        "PmtId": {
                          "InstrId": "INSTR%s",
                          "EndToEndId": "E2E%s",
                          "TxId": "TX%s"
                        },
                        "IntrBkSttlmAmt": {"Value": "10000", "Ccy": "VND"},
                        "Dbtr": {"Nm": "NGUYEN VAN A"},
                        "DbtrAcct": {"Id": {"Othr": {"Id": "%s"}}, "Tp": {"Prtry": "ACCOUNT"}},
                        "Cdtr": {"Nm": "AUTO DAO DUC N"},
                        "CdtrAcct": {"Id": {"Othr": {"Id": "%s"}}, "Tp": {"Prtry": "ACCOUNT"}},
                        "ChrgBr": "SLEV"
                      }]
                    }
                  }
                }
                """.formatted(suffix, suffix, suffix, suffix, suffix, debtorAccount, creditorAccount);
    }

    private String camt033(String originalSuffix) {
        String copySuffix = suffix();
        return """
                {
                  "AppHdr": {
                    "Fr": {"FIId": {"FinInstnId": {"ClrSysMmbId": {"MmbId": "SGTTVNVX"}}}},
                    "To": {"FIId": {"FinInstnId": {"ClrSysMmbId": {"MmbId": "HVBKVNVX"}}}},
                    "BizMsgIdr": "0101SGTTVNVX20260714120000%s",
                    "MsgDefIdr": "camt.033.001.07",
                    "BizSvc": "A2A",
                    "CreDt": "2026-07-14T05:00:00Z"
                  },
                  "Document": {
                    "ReqForDplct": {
                      "Assgnmt": {
                        "Id": "0101SGTTVNVX20260714120000%s",
                        "Assgnr": {"Agt": {"FinInstnId": {"ClrSysMmbId": {"MmbId": "SGTTVNVX"}}}},
                        "Assgne": {"Agt": {"FinInstnId": {"ClrSysMmbId": {"MmbId": "HVBKVNVX"}}}},
                        "CreDtTm": "2026-07-14T05:00:00Z"
                      },
                      "Case": {
                        "Id": "CA33SGTTVNVX20260714120000%s",
                        "Cretr": {"Agt": {"FinInstnId": {"ClrSysMmbId": {"MmbId": "SGTTVNVX"}}}}
                      },
                      "SplmtryData": [{
                        "Envlp": {
                          "Document": {
                            "PmtSch": {
                              "MsgId": "PA08HVBKVNVX20260714120000%s",
                              "ShortBizId": {
                                "TxId": "TX%s",
                                "IntrBkSttlmDt": "2026-07-14"
                              }
                            }
                          }
                        }
                      }]
                    }
                  }
                }
                """.formatted(copySuffix, copySuffix, copySuffix, originalSuffix, originalSuffix);
    }

    private String pacs004(String refundSuffix, String originalSuffix) {
        return """
                {
                  "AppHdr": {
                    "Fr": {"FIId": {"FinInstnId": {"ClrSysMmbId": {"MmbId": "HVBKVNVX"}}}},
                    "To": {"FIId": {"FinInstnId": {"ClrSysMmbId": {"MmbId": "SGTTVNVX"}}}},
                    "BizMsgIdr": "0300HVBKVNVX20260714120000%s",
                    "MsgDefIdr": "pacs.004.001.14",
                    "BizSvc": "A2A",
                    "CreDt": "2026-07-14T05:00:00Z"
                  },
                  "Document": {
                    "PmtRtr": {
                      "GrpHdr": {
                        "MsgId": "PA04HVBKVNVX20260714120000%s",
                        "CreDtTm": "2026-07-14T05:00:00Z"
                      },
                      "TxInf": [{
                        "RtrId": "RT%s",
                        "OrgnlTxId": "TX%s",
                        "RtrdIntrBkSttlmAmt": {"Value": "10000", "Ccy": "VND"}
                      }]
                    }
                  }
                }
                """.formatted(refundSuffix, refundSuffix, refundSuffix, originalSuffix);
    }

    private String pacs002(String notifySuffix, String originalMsgId, String originalMsgDefIdr,
                           String originalTxId, String status, String reasonCode) {
        String reason = reasonCode == null || reasonCode.isBlank()
                ? ""
                : """
                        ,
                        "StsRsnInf": [{
                          "Rsn": {"Prtry": "%s"},
                          "AddtlInf": ["Rejected by receiving bank"]
                        }]
                        """.formatted(reasonCode);
        return """
                {
                  "AppHdr": {
                    "Fr": {"FIId": {"FinInstnId": {"ClrSysMmbId": {"MmbId": "SGTTVNVX"}}}},
                    "To": {"FIId": {"FinInstnId": {"ClrSysMmbId": {"MmbId": "HVBKVNVX"}}}},
                    "BizMsgIdr": "0200SGTTVNVX20260714120000%s",
                    "MsgDefIdr": "pacs.002.001.15",
                    "BizSvc": "A2A",
                    "CreDt": "2026-07-14T05:00:00Z"
                  },
                  "Document": {
                    "FIToFIPmtStsRpt": {
                      "GrpHdr": {"MsgId": "PA02SGTTVNVX20260714120000%s"},
                      "OrgnlGrpInfAndSts": [{
                        "OrgnlMsgId": "%s",
                        "OrgnlMsgNmId": "%s",
                        "GrpSts": "%s"
                      }],
                      "TxInfAndSts": [{
                        "OrgnlTxId": "%s",
                        "TxSts": "%s"%s
                      }]
                    }
                  }
                }
                """.formatted(notifySuffix, notifySuffix, originalMsgId, originalMsgDefIdr,
                status, originalTxId, status, reason);
    }

    private String suffix() {
        return String.format("%06d", Math.abs(System.nanoTime() % 1_000_000));
    }
}
