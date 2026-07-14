package quandev.com.mdpsimulator.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;


@Data
@Entity
@Table(name = "pss_fund_transfers")
public class PssFundTransferEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // --- Thông tin định danh thông điệp (Header & Group Header) ---
    @Column(length = 35, unique = true, nullable = false)
    private String bizMsgIdr; // Định danh duy nhất cho luồng xử lý nghiệp vụ [3, 4]

    @Column(length = 35, unique = true, nullable = false)
    private String msgId;     // Định danh duy nhất cho thông điệp pacs.008 [5, 6]

    @Column(length = 35)
    private String bizSvc;    // Loại dịch vụ, ví dụ: "A2A" [3, 7]

    // --- Thông tin giao dịch (Transaction Information) ---
    @Column(length = 35, unique = true, nullable = false)
    private String txId;      // Định danh giao dịch duy nhất của TCTV [8, 9]

    @Column(length = 35)
    private String endToEndId; // Định danh duy nhất xuyên suốt chuỗi thanh toán [8, 10]

    @Column(length = 35)
    private String instrId;   // Định danh lệnh giữa hai bên liên tiếp [11, 12]

    // --- Số tiền và Ngày hạch toán ---
    @Column(precision = 18, scale = 5, nullable = false)
    private BigDecimal amount; // Số tiền quyết toán (td=18, fd=5) [2, 13]

    @Column(length = 3)
    private String currency;   // Loại tiền tệ, ví dụ: "VND" [2, 14]

    private LocalDateTime creationDateTime; // Thời điểm tạo giao dịch [15]
    private LocalDate settlementDate;       // Ngày quyết toán liên ngân hàng [15]

    // --- Thông tin Người gửi (Debtor) ---
    @Column(length = 140)
    private String debtorName;      // Họ tên người gửi [16, 17]

    @Column(length = 34)
    private String debtorAccount;   // Số tài khoản người gửi [16, 18]

    @Column(length = 35)
    private String debtorAccType;   // Loại tài khoản (ACC hoặc C) [18]

    @Column(length = 34)
    private String debtorId;        // ID định danh (CCCD/Hộ chiếu...) [19, 20]

    @Column(length = 35)
    private String debtorIdType;    // Loại ID định danh [21]

    @Column(length = 35)
    private String debtorAgentId;   // Mã BIC ngân hàng gửi [18, 22]

    // --- Thông tin Người nhận (Creditor) ---
    @Column(length = 140)
    private String creditorName;    // Họ tên người nhận [23, 24]

    @Column(length = 34)
    private String creditorAccount; // Số tài khoản người nhận [25, 26]

    @Column(length = 35)
    private String creditorAccType; // Loại tài khoản người nhận [25, 27]

    @Column(length = 34)
    private String creditorId;      // ID định danh người nhận [28]

    @Column(length = 35)
    private String creditorAgentId; // Mã BIC ngân hàng nhận [29, 30]

    // --- Thông tin bổ sung ---
    @Column(length = 140)
    private String instructionInfo; // Nội dung chuyển tiền (không dấu) [27, 31]

    @Column(length = 35)
    private String chargeBearer;    // Hình thức phí (mặc định "SLEV") [22, 32]

    @Column(length = 4)
    private String transactionStatus;
    /*
       Mã trạng thái giao dịch (TxSts):
       - ACPT: Thành công (Accepted) [3, 4]
       - RJCT: TCNL từ chối (Rejected) [4, 5]
       - DNID: PSS từ chối do lỗi nghiệp vụ/kỹ thuật [4, 6]
       - TOUT: Timeout (Không phản hồi trong SLA 15s) [4, 7]
       - EXPR: Chưa nhận kết quả cuối cùng hoặc lỗi validate [4, 8]
    */

    @Column(length = 35)
    private String reasonCode;
    /*
       Mã lỗi nghiệp vụ (StsRsn.Prtry):
       Lấy từ cụm StsRsnInf để xác định nguyên nhân chi tiết (ví dụ: ERR-1001) [9, 10].
    */

    @Column(length = 500)
    private String reasonDescription;
    /*
       Nội dung lỗi chi tiết (AddtlInf):
       Mô tả bằng văn bản về lý do từ chối giao dịch [9].
    */

    @Column(length = 35)
    private String tcnlRefId;
    /*
       Mã giao dịch tại TCNL (AcctSvcrRef):
       Mã tham chiếu do ngân hàng thụ hưởng trả về khi hạch toán thành công [11, 12].
    */

    @Column(length = 4)
    private String secondaryStatus;
    /*
       Trạng thái phụ (InstdTxSts.Cd):
       Sử dụng trong kịch bản TCNL phản hồi muộn sau khi PSS đã chốt trạng thái TOUT/EXPR [13, 14].
    */

    private LocalDateTime responseDateTime; // Thời điểm nhận được bản tin pacs.002 [15]
}