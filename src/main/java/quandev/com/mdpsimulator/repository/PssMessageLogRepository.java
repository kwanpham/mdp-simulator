package quandev.com.mdpsimulator.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import quandev.com.mdpsimulator.entity.PssMessageLogEntity;

import java.util.Optional;

public interface PssMessageLogRepository extends JpaRepository<PssMessageLogEntity, Long> {

    boolean existsByBizMsgIdr(String bizMsgIdr);

    boolean existsByMsgId(String msgId);

    Optional<PssMessageLogEntity> findFirstByTxIdAndDirectionOrderByCreatedAtDesc(String txId, String direction);
}
