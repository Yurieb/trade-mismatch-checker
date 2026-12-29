package com.trademismatch.runs;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MismatchRepository extends JpaRepository<MismatchEntity, Long> {

	/** Most urgent first. The id keeps ties in the order the matcher gave them. */
	List<MismatchEntity> findByRunIdOrderBySettlementDateAscMoneyAffectedDescIdAsc(Long runId);

	List<MismatchEntity> findByRunIdAndStatusOrderBySettlementDateAscMoneyAffectedDescIdAsc(
			Long runId, MismatchStatus status);

	@Query("SELECT m.run.id FROM MismatchEntity m WHERE m.id = :id")
	Optional<Long> findRunId(Long id);
}
