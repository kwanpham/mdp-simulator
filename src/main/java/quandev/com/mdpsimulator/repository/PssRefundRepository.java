package quandev.com.mdpsimulator.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import quandev.com.mdpsimulator.entity.PssRefundEntity;

import java.math.BigDecimal;
import java.util.Optional;

public interface PssRefundRepository extends JpaRepository<PssRefundEntity, Long> {

    boolean existsByRtrId(String rtrId);

    Optional<PssRefundEntity> findByRtrId(String rtrId);

    Optional<PssRefundEntity> findByMsgId(String msgId);

    @Query("""
            select coalesce(sum(r.amount), 0)
            from PssRefundEntity r
            where r.originalTxId = :originalTxId
              and r.transactionStatus = :transactionStatus
            """)
    BigDecimal sumAmountByOriginalTxIdAndTransactionStatus(@Param("originalTxId") String originalTxId,
                                                           @Param("transactionStatus") String transactionStatus);
}
