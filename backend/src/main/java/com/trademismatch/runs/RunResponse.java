package com.trademismatch.runs;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** The JSON for a run, including every row that was rejected. */
public record RunResponse(
		Long id,
		LocalDate asOf,
		String bankFileName,
		String brokerFileName,
		Instant createdAt,
		List<BadRow> badRows) {

	public record BadRow(FileSource source, int lineNumber, String tradeRef, String reason) {
	}

	static RunResponse of(RunEntity run, List<BadRowEntity> badRows) {
		return new RunResponse(run.getId(), run.getAsOf(), run.getBankFileName(),
				run.getBrokerFileName(), run.getCreatedAt(),
				badRows.stream()
						.map(row -> new BadRow(row.getSource(), row.getLineNumber(),
								row.getTradeRef(), row.getReason()))
						.toList());
	}
}
