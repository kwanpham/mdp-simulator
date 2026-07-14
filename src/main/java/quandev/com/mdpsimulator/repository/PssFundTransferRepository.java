package quandev.com.mdpsimulator.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import quandev.com.mdpsimulator.entity.PssFundTransferEntity;

import java.util.Optional;

public interface PssFundTransferRepository extends JpaRepository<PssFundTransferEntity, Long> {

    boolean existsByBizMsgIdr(String bizMsgIdr);

    boolean existsByMsgId(String msgId);

    boolean existsByTxId(String txId);

    Optional<PssFundTransferEntity> findByTxId(String txId);

    Optional<PssFundTransferEntity> findByMsgId(String msgId);
}
