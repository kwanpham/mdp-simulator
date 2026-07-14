package quandev.com.mdpsimulator.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "pss_refunds")
public class PssRefundEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 35, unique = true, nullable = false)
    private String rtrId;

    @Column(length = 35, unique = true, nullable = false)
    private String bizMsgIdr;

    @Column(length = 35, unique = true, nullable = false)
    private String msgId;

    @Column(length = 35, nullable = false)
    private String originalTxId;

    @Column(precision = 18, scale = 5, nullable = false)
    private BigDecimal amount;

    @Column(length = 3, nullable = false)
    private String currency;

    @Column(length = 4, nullable = false)
    private String transactionStatus;

    @Column(length = 35)
    private String reasonCode;

    @Column(length = 500)
    private String reasonDescription;

    private LocalDateTime creationDateTime;

    private LocalDateTime responseDateTime;
}
