package quandev.com.mdpsimulator.pss;

import org.junit.jupiter.api.Test;
import quandev.com.mdpsimulator.dto.PssMessageContext;
import quandev.com.mdpsimulator.util.JsonUtils;
import tools.jackson.databind.JsonNode;

import static org.assertj.core.api.Assertions.assertThat;

class PssMessageParserBuilderTests {

    private final PssMessageParser parser = new PssMessageParser();
    private final PssIso20022MessageBuilder builder = new PssIso20022MessageBuilder();

    @Test
    void parsesAppHdrAndDocumentForPacs008() {
        PssMessageContext context = parser.parse("HVBKVNVX", "transfer", "SGTTVNVX", pacs008());

        assertThat(context.msgDefIdr()).isEqualTo("pacs.008.001.13");
        assertThat(context.bizMsgIdr()).isEqualTo("0200HVBKVNVX20260714120000ABCDEF");
        assertThat(context.msgId()).isEqualTo("PA08HVBKVNVX20260714120000ABCDEF");
        assertThat(context.txId()).isEqualTo("TXABCDEF");
        assertThat(context.creditorAccount()).isEqualTo("1877636388888");
    }

    @Test
    void buildsPacs002WithOriginalReferences() {
        PssMessageContext context = parser.parse("HVBKVNVX", "transfer", "SGTTVNVX", pacs008());

        JsonNode pacs002 = builder.buildPacs002(context, "ACPT", null, "Accepted for processing");

        assertThat(JsonUtils.getStringVal(pacs002, "/AppHdr/MsgDefIdr")).isEqualTo("pacs.002.001.15");
        assertThat(JsonUtils.getStringVal(pacs002,
                "/Document/FIToFIPmtStsRpt/OrgnlGrpInfAndSts/0/OrgnlMsgId"))
                .isEqualTo("PA08HVBKVNVX20260714120000ABCDEF");
        assertThat(JsonUtils.getStringVal(pacs002,
                "/Document/FIToFIPmtStsRpt/TxInfAndSts/0/OrgnlTxId")).isEqualTo("TXABCDEF");
        assertThat(JsonUtils.getStringVal(pacs002,
                "/Document/FIToFIPmtStsRpt/TxInfAndSts/0/TxSts")).isEqualTo("ACPT");
    }

    @Test
    void buildsCamt004ForInquiryAccount() {
        PssMessageContext context = parser.parse("SGTTVNVX", "inquiry", "HVBKVNVX", camt003());

        JsonNode camt004 = builder.buildCamt004(context, "AUTO DAO DUC N", "ACPT", "Accepted");

        assertThat(JsonUtils.getStringVal(camt004, "/AppHdr/MsgDefIdr")).isEqualTo("camt.004.001.10");
        assertThat(JsonUtils.getStringVal(camt004, "/Document/RptOrErr/OrgnlBizQry/MsgId"))
                .isEqualTo("CA03SGTTVNVX20260714120000ABCDEF");
        assertThat(JsonUtils.getStringVal(camt004, "/Document/RptOrErr/AcctRpt/0/AcctNm"))
                .isEqualTo("AUTO DAO DUC N");
    }

    @Test
    void parsesPacs002InboundArrayShapeAndBuildsForwardedStatus() {
        PssMessageContext context = parser.parse("SGTTVNVX", "notify", "HVBKVNVX", pacs002InboundArray());

        JsonNode forwarded = builder.buildPacs002StatusNotify(context);

        assertThat(context.msgDefIdr()).isEqualTo("pacs.002.001.15");
        assertThat(context.originalMsgId()).isEqualTo("PA08HVBKVNVX20260714120000ABCDEF");
        assertThat(context.originalMsgDefIdr()).isEqualTo("pacs.008.001.13");
        assertThat(context.originalTxId()).isEqualTo("TXABCDEF");
        assertThat(context.transactionStatus()).isEqualTo("RJCT");
        assertThat(context.reasonCode()).isEqualTo("ERR-1001");
        assertThat(JsonUtils.getStringVal(forwarded,
                "/Document/FIToFIPmtStsRpt/OrgnlGrpInfAndSts/0/OrgnlMsgId"))
                .isEqualTo("PA08HVBKVNVX20260714120000ABCDEF");
        assertThat(JsonUtils.getStringVal(forwarded,
                "/Document/FIToFIPmtStsRpt/TxInfAndSts/0/OrgnlTxId")).isEqualTo("TXABCDEF");
        assertThat(JsonUtils.getStringVal(forwarded,
                "/Document/FIToFIPmtStsRpt/TxInfAndSts/0/TxSts")).isEqualTo("RJCT");
    }

    @Test
    void parsesPacs002InboundNonArrayShape() {
        PssMessageContext context = parser.parse("SGTTVNVX", "notify", "HVBKVNVX", pacs002InboundNonArray());

        assertThat(context.msgId()).isEqualTo("PA02SGTTVNVX20260714120000ABCDEF");
        assertThat(context.originalMsgId()).isEqualTo("PA08HVBKVNVX20260714120000ABCDEF");
        assertThat(context.originalTxId()).isEqualTo("TXABCDEF");
        assertThat(context.transactionStatus()).isEqualTo("ACPT");
    }

    @Test
    void parsesCamt033AndBuildsCamt034WithOriginalDocument() {
        PssMessageContext copyContext = parser.parse("SGTTVNVX", "transaction-copy", "HVBKVNVX", camt033());
        PssMessageContext originalContext = parser.parse("HVBKVNVX", "transfer", "SGTTVNVX", pacs008());

        JsonNode camt034 = builder.buildCamt034Copy(copyContext, originalContext.rootNode(), originalContext.msgDefIdr());

        assertThat(copyContext.msgDefIdr()).isEqualTo("camt.033.001.07");
        assertThat(copyContext.originalTxId()).isEqualTo("TXABCDEF");
        assertThat(JsonUtils.getStringVal(camt034, "/AppHdr/MsgDefIdr")).isEqualTo("camt.034.001.07");
        assertThat(JsonUtils.getStringVal(camt034, "/Document/Dplct/Dplct/Tp"))
                .isEqualTo("pacs.008.001.13");
        assertThat(JsonUtils.getStringVal(camt034,
                "/Document/Dplct/Dplct/Data/Any/Document/FIToFICstmrCdtTrf/CdtTrfTxInf/0/PmtId/TxId"))
                .isEqualTo("TXABCDEF");
    }

    private String pacs008() {
        return """
                {
                  "AppHdr": {
                    "Fr": {"FIId": {"FinInstnId": {"ClrSysMmbId": {"MmbId": "HVBKVNVX"}}}},
                    "To": {"FIId": {"FinInstnId": {"ClrSysMmbId": {"MmbId": "SGTTVNVX"}}}},
                    "BizMsgIdr": "0200HVBKVNVX20260714120000ABCDEF",
                    "MsgDefIdr": "pacs.008.001.13",
                    "BizSvc": "A2A",
                    "CreDt": "2026-07-14T05:00:00Z"
                  },
                  "Document": {
                    "FIToFICstmrCdtTrf": {
                      "GrpHdr": {"MsgId": "PA08HVBKVNVX20260714120000ABCDEF"},
                      "CdtTrfTxInf": [{
                        "PmtId": {"InstrId": "INSTRABCDEF", "EndToEndId": "E2EABCDEF", "TxId": "TXABCDEF"},
                        "IntrBkSttlmAmt": {"Value": "10000", "Ccy": "VND"},
                        "DbtrAcct": {"Id": {"Othr": {"Id": "1223322233"}}},
                        "CdtrAcct": {"Id": {"Othr": {"Id": "1877636388888"}}}
                      }]
                    }
                  }
                }
                """;
    }

    private String camt003() {
        return """
                {
                  "AppHdr": {
                    "Fr": {"FIId": {"FinInstnId": {"ClrSysMmbId": {"MmbId": "SGTTVNVX"}}}},
                    "To": {"FIId": {"FinInstnId": {"ClrSysMmbId": {"MmbId": "HVBKVNVX"}}}},
                    "BizMsgIdr": "0100SGTTVNVX20260714120000ABCDEF",
                    "MsgDefIdr": "camt.003.001.08",
                    "BizSvc": "A2A",
                    "CreDt": "2026-07-14T05:00:00Z"
                  },
                  "Document": {
                    "GetAcct": {
                      "MsgHdr": {"MsgId": "CA03SGTTVNVX20260714120000ABCDEF"},
                      "AcctQryDef": {
                        "AcctCrit": {
                          "NewCrit": {
                            "SchCrit": [{
                              "AcctId": [{"EQ": {"Othr": {"Id": "1877636388888"}}}]
                            }]
                          }
                        }
                      }
                    }
                  }
                }
                """;
    }

    private String camt033() {
        return """
                {
                  "AppHdr": {
                    "Fr": {"FIId": {"FinInstnId": {"ClrSysMmbId": {"MmbId": "SGTTVNVX"}}}},
                    "To": {"FIId": {"FinInstnId": {"ClrSysMmbId": {"MmbId": "HVBKVNVX"}}}},
                    "BizMsgIdr": "0101SGTTVNVX20260714120000ABCDEF",
                    "MsgDefIdr": "camt.033.001.07",
                    "BizSvc": "A2A",
                    "CreDt": "2026-07-14T05:00:00Z"
                  },
                  "Document": {
                    "ReqForDplct": {
                      "Assgnmt": {"Id": "0101SGTTVNVX20260714120000ABCDEF"},
                      "Case": {"Id": "CA33SGTTVNVX20260714120000ABCDEF"},
                      "SplmtryData": [{
                        "Envlp": {
                          "Document": {
                            "PmtSch": {
                              "MsgId": "PA08HVBKVNVX20260714120000ABCDEF",
                              "ShortBizId": {"TxId": "TXABCDEF"}
                            }
                          }
                        }
                      }]
                    }
                  }
                }
                """;
    }

    private String pacs002InboundArray() {
        return """
                {
                  "AppHdr": {
                    "Fr": {"FIId": {"FinInstnId": {"ClrSysMmbId": {"MmbId": "SGTTVNVX"}}}},
                    "To": {"FIId": {"FinInstnId": {"ClrSysMmbId": {"MmbId": "HVBKVNVX"}}}},
                    "BizMsgIdr": "0200SGTTVNVX20260714120000ABCDEF",
                    "MsgDefIdr": "pacs.002.001.15",
                    "BizSvc": "A2A",
                    "CreDt": "2026-07-14T05:00:00Z"
                  },
                  "Document": {
                    "FIToFIPmtStsRpt": {
                      "GrpHdr": {"MsgId": "PA02SGTTVNVX20260714120000ABCDEF"},
                      "OrgnlGrpInfAndSts": [{
                        "OrgnlMsgId": "PA08HVBKVNVX20260714120000ABCDEF",
                        "OrgnlMsgNmId": "pacs.008.001.13",
                        "GrpSts": "RJCT"
                      }],
                      "TxInfAndSts": [{
                        "OrgnlTxId": "TXABCDEF",
                        "TxSts": "RJCT",
                        "StsRsnInf": [{
                          "Rsn": {"Prtry": "ERR-1001"},
                          "AddtlInf": ["Account number is invalid"]
                        }]
                      }]
                    }
                  }
                }
                """;
    }

    private String pacs002InboundNonArray() {
        return """
                {
                  "AppHdr": {
                    "Fr": {"FIId": {"FinInstnId": {"ClrSysMmbId": {"MmbId": "SGTTVNVX"}}}},
                    "To": {"FIId": {"FinInstnId": {"ClrSysMmbId": {"MmbId": "HVBKVNVX"}}}},
                    "BizMsgIdr": "0200SGTTVNVX20260714120000NONARY",
                    "MsgDefIdr": "pacs.002.001.15",
                    "BizSvc": "A2A",
                    "CreDt": "2026-07-14T05:00:00Z"
                  },
                  "Document": {
                    "FIToFIPmtStsRpt": {
                      "GrpHdr": {"MsgId": "PA02SGTTVNVX20260714120000ABCDEF"},
                      "OrgnlGrpInfAndSts": {
                        "OrgnlMsgId": "PA08HVBKVNVX20260714120000ABCDEF",
                        "OrgnlMsgNmId": "pacs.008.001.13",
                        "GrpSts": "ACPT"
                      },
                      "TxInfAndSts": {
                        "OrgnlTxId": "TXABCDEF",
                        "TxSts": "ACPT"
                      }
                    }
                  }
                }
                """;
    }
}
