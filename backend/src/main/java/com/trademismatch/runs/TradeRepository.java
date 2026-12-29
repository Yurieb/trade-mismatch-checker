package com.trademismatch.runs;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TradeRepository extends JpaRepository<TradeEntity, Long> {

	List<TradeEntity> findByRunIdAndTradeRefOrderByIdAsc(Long runId, String tradeRef);
}
