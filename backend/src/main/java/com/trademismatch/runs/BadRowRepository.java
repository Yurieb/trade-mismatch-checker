package com.trademismatch.runs;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BadRowRepository extends JpaRepository<BadRowEntity, Long> {

	List<BadRowEntity> findByRunIdOrderBySourceAscLineNumberAsc(Long runId);

	List<BadRowEntity> findAllByOrderBySourceAscLineNumberAsc();
}
