package com.trademismatch.runs;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Lists the mismatches of a run and updates their status and note. */
@Service
public class MismatchService {

	private final RunRepository runs;
	private final MismatchRepository mismatches;

	public MismatchService(RunRepository runs, MismatchRepository mismatches) {
		this.runs = runs;
		this.mismatches = mismatches;
	}

	/** A null status returns all of them. */
	@Transactional(readOnly = true)
	public List<MismatchEntity> find(Long runId, MismatchStatus status) {
		if (!runs.existsById(runId)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "There is no run " + runId);
		}
		return status == null
				? mismatches.findByRunIdOrderBySettlementDateAscMoneyAffectedDescIdAsc(runId)
				: mismatches.findByRunIdAndStatusOrderBySettlementDateAscMoneyAffectedDescIdAsc(runId, status);
	}

	@Transactional(readOnly = true)
	public RunSummary summarise(Long runId) {
		return RunSummary.of(find(runId, null));
	}

	@Transactional
	public MismatchEntity update(Long id, MismatchUpdate update) {
		if (update.status() == null && update.note() == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Send a status, a note or both");
		}
		MismatchEntity mismatch = mismatches.findById(id).orElseThrow(
				() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "There is no mismatch " + id));
		if (update.status() != null) {
			mismatch.setStatus(update.status());
		}
		if (update.note() != null) {
			mismatch.setNote(update.note());
		}
		// No save() needed: JPA writes the changes when the transaction ends
		return mismatch;
	}
}
