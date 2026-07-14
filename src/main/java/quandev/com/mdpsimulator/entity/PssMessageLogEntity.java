package quandev.com.mdpsimulator.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "pss_message_logs")
public class PssMessageLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 35)
    private String bizMsgIdr;

    @Column(length = 35)
    private String msgId;

    @Column(length = 35)
    private String txId;

    @Column(length = 80)
    private String msgDefIdr;

    @Column(length = 40)
    private String process;

    @Column(length = 35)
    private String senderId;

    @Column(length = 35)
    private String receiverId;

    @Column(length = 20)
    private String direction;

    @Column(length = 35)
    private String statusCode;

    @Column(length = 500)
    private String statusMessage;

    @Lob
    private String content;

    private LocalDateTime createdAt;
}
