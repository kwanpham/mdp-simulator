# MDP PSS Simulator

Project Spring Boot gia lap he thong thanh toan trung gian MDP/PSS cho cac luong ISO 20022 JSON. Ung dung nhan request theo endpoint PSS, parse `AppHdr` + `Document`, luu log/giao dich vao H2, build response ISO 20022 va gui callback webhook cho cac luong bat dong bo.

## Tinh nang chinh

- Endpoint inbound chung: `POST`/`PUT /incoming/v2/{senderId}/{process}/{receiverId}`
- Ho tro cac message/process:
  - `inquiry` + `camt.003.001.08` -> response sync `camt.004.001.10`
  - `transfer` + `pacs.008.001.13` -> luu giao dich, callback `notify` + `pacs.002.001.15`
  - `refund` + `pacs.004.001.14` -> luu refund, callback `notify-refund` + `pacs.002.001.15`
  - `transaction-inquiry` + `pacs.028.001.06` -> callback `notify` + `pacs.002.001.15`
  - `transaction-copy` + `camt.033.001.07` -> callback `notify-transaction-copy` + `camt.034.001.07`
  - `notify`, `notify-refund`, `notify-transaction-inquiry` + `pacs.002.001.15` -> chi tra HTTP 200 sync, khong callback tiep
- Gia lap ket qua chieu di bang `src/main/resources/outboundAcc.json`
- Luu raw inbound/outbound message vao `PssMessageLogEntity`
- H2 in-memory database va H2 console cho dev/test

## Yeu cau moi truong

- Java 21
- Maven Wrapper co san trong project (`mvnw`, `mvnw.cmd`)

## Chay ung dung

Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

Mac/Linux:

```bash
./mvnw spring-boot:run
```

Mac dinh ung dung chay tai:

- API: `http://localhost:8080`
- H2 console: `http://localhost:8080/h2-console`
- JDBC URL: `jdbc:h2:mem:mdpsim`
- Username: `sa`
- Password: de trong

## Cau hinh

File cau hinh chinh: `src/main/resources/application.properties`

```properties
spring.datasource.url=jdbc:h2:mem:mdpsim;MODE=PostgreSQL;DATABASE_TO_UPPER=false
spring.jpa.hibernate.ddl-auto=update
spring.h2.console.enabled=true
pss.bank.webhook.base-url=http://localhost:8086
pss.bank.webhook.enabled=true
pss.bank.authorization=
pss.bank.signature=
```

Webhook callback se gui ve:

```text
{pss.bank.webhook.base-url}/incoming/v2/VPSSVNVX/{process}/{receiverId}
```

Trong test, webhook duoc tat bang `pss.bank.webhook.enabled=false` de khong goi network that.

## Du lieu gia lap

`src/main/resources/outboundAcc.json` dung de gia lap ket qua tra ve tu bank chieu di.

Vi du:

```json
{
  "account": "0129837244",
  "name": "HA NAM NINH",
  "settlementStatus": "ACSP",
  "de039": "ERR-0029"
}
```

Y nghia co ban:

- `de039 = 00` hoac blank -> accepted
- `ERR-0029` -> timeout, transaction status `TOUT`
- `ERR-0031` -> internal error, transaction status `RJCT`
- `ERR-100x` -> loi nghiep vu account/amount/currency

Service van fallback hieu cac ma cu `68` va `96`, nhung nen khai bao bang ma loi chi tiet `ERR-xxxx`.

## API inbound

Tat ca request nhan raw JSON ISO 20022:

```http
PUT /incoming/v2/{senderId}/{process}/{receiverId}
Content-Type: application/json
Signature: optional
Authorization: optional
```

Response sync co dang:

```json
{
  "headerResponse": {
    "messageId": "...",
    "createDate": "...",
    "from": "VPSSVNVX",
    "to": "...",
    "process": "..."
  },
  "responseStatus": {
    "code": "OK",
    "message": "success"
  }
}
```

Loi format, duplicate, not found van tra HTTP 200 voi `responseStatus.code = ERR-xxxx` theo behavior simulator hien tai.

## Chay test

Windows:

```powershell
.\mvnw.cmd test
```

Mac/Linux:

```bash
./mvnw test
```

Test hien co bao phu:

- controller inbound flow
- parser/builder ISO 20022
- webhook routing va skip webhook cho message sync-only
- mapping `outboundAcc.json` sang status/reason code

## Luu y bao mat

Khong commit token, cookie, API key, MCP config hoac agent config ca nhan. Cac file local/AI config nhu `config.json`, `.agents/`, `.claude/`, `.claude-plugin/`, `.codex/`, `.mcp/`, `.env*` da duoc ignore trong `.gitignore`.
