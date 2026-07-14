# MDP PSS Simulator

MDP PSS Simulator là project Spring Boot giả lập hệ thống thanh toán trung gian MDP/PSS cho các luồng ISO 20022 dạng JSON. Project được xây dựng theo hướng tham khảo cấu trúc và cách tổ chức luồng xử lý từ hệ thống giả lập ACH NAPAS của tác giả KwanPham, sau đó điều chỉnh sang nghiệp vụ PSS/MDP: endpoint `/incoming/v2`, wrapper `AppHdr` + `Document`, các message `camt.*` và `pacs.*`, log bản tin, lưu giao dịch, và gửi callback webhook cho các luồng bất đồng bộ.

Mục tiêu của project là phục vụ phát triển, kiểm thử tích hợp, và mô phỏng hành vi PSS trước khi kết nối hệ thống thật.

## Tính Năng Chính

- Endpoint inbound chung: `POST`/`PUT /incoming/v2/{senderId}/{process}/{receiverId}`
- Parse ISO 20022 JSON từ `AppHdr` và `Document`
- Route xử lý theo `process` + `AppHdr.MsgDefIdr`
- Lưu giao dịch chuyển tiền, hoàn trả, và log raw message
- Build response/callback ISO 20022 nội bộ
- Giả lập kết quả chiều đi bằng `src/main/resources/outboundAcc.json`
- Hỗ trợ H2 in-memory database và H2 console cho dev/test

## Luồng Message Đang Hỗ Trợ

| Process | Message nhận | Hành vi |
| --- | --- | --- |
| `inquiry` | `camt.003.001.08` | Trả sync `camt.004.001.10`, không gửi webhook |
| `transfer` | `pacs.008.001.13` | Lưu giao dịch, callback `notify` + `pacs.002.001.15` |
| `refund` | `pacs.004.001.14` | Lưu hoàn trả, callback `notify-refund` + `pacs.002.001.15` |
| `transaction-inquiry` | `pacs.028.001.06` | Callback `notify` + `pacs.002.001.15` |
| `transaction-copy` | `camt.033.001.07` | Callback `notify-transaction-copy` + `camt.034.001.07` |
| `notify` | `pacs.002.001.15` | Chỉ trả HTTP 200 sync, không callback tiếp |
| `notify-refund` | `pacs.002.001.15` | Chỉ trả HTTP 200 sync, không callback tiếp |
| `notify-transaction-inquiry` | `pacs.002.001.15` | Chỉ trả HTTP 200 sync, không callback tiếp |

## Yêu Cầu Môi Trường

- Java 21
- Maven Wrapper có sẵn trong project (`mvnw`, `mvnw.cmd`)

## Chạy Ứng Dụng

Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

macOS/Linux:

```bash
./mvnw spring-boot:run
```

Mặc định ứng dụng chạy tại:

- API: `http://localhost:8080`
- H2 console: `http://localhost:8080/h2-console`
- JDBC URL: `jdbc:h2:mem:mdpsim`
- Username: `sa`
- Password: để trống

## Cấu Hình

File cấu hình chính: `src/main/resources/application.properties`

```properties
spring.datasource.url=jdbc:h2:mem:mdpsim;MODE=PostgreSQL;DATABASE_TO_UPPER=false
spring.jpa.hibernate.ddl-auto=update
spring.h2.console.enabled=true
pss.bank.webhook.base-url=http://localhost:8086
pss.bank.webhook.enabled=true
pss.bank.authorization=
pss.bank.signature=
```

Webhook callback sẽ gửi về:

```text
{pss.bank.webhook.base-url}/incoming/v2/VPSSVNVX/{process}/{receiverId}
```

Trong môi trường test, webhook được tắt bằng `pss.bank.webhook.enabled=false` để không gọi network thật.

## Dữ Liệu Giả Lập Chiều Đi

File `src/main/resources/outboundAcc.json` dùng để giả lập kết quả phản hồi từ ngân hàng chiều đi.

Ví dụ:

```json
{
  "account": "0129837244",
  "name": "HA NAM NINH",
  "settlementStatus": "ACSP",
  "de039": "ERR-0029"
}
```

Ý nghĩa cơ bản:

- `de039 = 00` hoặc blank: accepted
- `ERR-0029`: timeout, transaction status `TOUT`
- `ERR-0031`: internal error, transaction status `RJCT`
- `ERR-100x`: lỗi nghiệp vụ account/amount/currency

Service vẫn fallback hiểu các mã cũ `68` và `96`, nhưng dữ liệu mới nên khai báo bằng mã lỗi chi tiết `ERR-xxxx`.

## API Inbound

Tất cả request nhận raw JSON ISO 20022:

```http
PUT /incoming/v2/{senderId}/{process}/{receiverId}
Content-Type: application/json
Signature: optional
Authorization: optional
```

Response sync có dạng:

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

Theo behavior simulator hiện tại, lỗi format, duplicate, not found vẫn trả HTTP 200 với `responseStatus.code = ERR-xxxx`.

## Chạy Test

Windows:

```powershell
.\mvnw.cmd test
```

macOS/Linux:

```bash
./mvnw test
```

Test hiện có bao phủ:

- Controller inbound flow
- Parser/builder ISO 20022
- Webhook routing và skip webhook cho message sync-only
- Mapping `outboundAcc.json` sang status/reason code

## Lưu Ý Bảo Mật

Không commit token, cookie, API key, MCP config hoặc agent config cá nhân. Các file local/AI config như `config.json`, `.agents/`, `.claude/`, `.claude-plugin/`, `.codex/`, `.mcp/`, `.env*` đã được ignore trong `.gitignore`.
