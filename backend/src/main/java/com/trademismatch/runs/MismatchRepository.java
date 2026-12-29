package com.trademismatch.runs;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface MismatchRepository extends JpaRepository<MismatchEntity, Long> {

	/** Most urgent first. The id keeps ties in the order the matcher gave them. */
	List<MismatchEntity> findByRunIdOrderBySettlementDateAscMoneyAffectedDescIdAsc(Long runId);

	List<MismatchEntity> findByRunIdAndStatusOrderBySettlementDateAscMoneyAffectedDescIdAsc(
			Long runId, MismatchStatus status);
}
