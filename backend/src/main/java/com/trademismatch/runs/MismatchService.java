package com.trademismatch.runs;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Lists the mismatches of a run and updates their status and note. */
@Service
public class MismatchService {

	private static final int MAX_NOTE_LENGTH = 500;

	private final RunRepository runs;
	private final MismatchRepository mismatches;
	private final TradeRepository trades;

	public MismatchService(RunRepository runs, MismatchRepository mismatches, TradeRepository trades) {
		this.runs = runs;
		this.mismatches = mismatches;
		this.trades = trades;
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

	/** The full bank and broker records behind a mismatch. */
	@Transactional(readOnly = true)
	public TradeRecords findTrades(Long id) {
		MismatchEntity mismatch = findOne(id);
		return TradeRecords.of(trades.findByRunIdAndTradeRefOrderByIdAsc(
				mismatch.getRun().getId(), mismatch.getTradeRef()));
	}

	@Transactional
	public MismatchEntity update(Long id, MismatchUpdate update) {
		if (update.status() == null && update.note() == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Send a status, a note or both");
		}
		MismatchEntity mismatch = findOne(id);
		if (update.status() != null) {
			mismatch.setStatus(update.status());
		}
		if (update.note() != null) {
			mismatch.setNote(cleanNote(update.note()));
		}
		// No save() needed: JPA writes the changes when the transaction ends
		return mismatch;
	}

	private MismatchEntity findOne(Long id) {
		return mismatches.findById(id).orElseThrow(
				() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "There is no mismatch " + id));
	}

	/** A blank note is saved as null, which removes it. */
	private String cleanNote(String note) {
		if (note.length() > MAX_NOTE_LENGTH) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"A note can have up to " + MAX_NOTE_LENGTH + " characters");
		}
		// PostgreSQL can't store this character in text
		if (note.indexOf('\0') >= 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The note contains an invalid character");
		}
		return note.isBlank() ? null : note.strip();
	}
}
