package com.trademismatch.runs;

import java.math.BigDecimal;
import java.util.List;

/**
 * Totals for a whole run. urgent and moneyAffected leave out fixed mismatches.
 * Money is text for the same reason as in MismatchResponse.
 */
public record RunSummary(int mismatches, int urgent, int fixed, String moneyAffected) {

	/** Overdue, or settling today or tomorrow. */
	private static final int URGENT_DAYS = 1;

	static RunSummary of(List<MismatchEntity> mismatches) {
		List<MismatchEntity> notFixed = mismatches.stream()
				.filter(mismatch -> mismatch.getStatus() != MismatchStatus.FIXED)
				.toList();
		int urgent = (int) notFixed.stream()
				.filter(mismatch -> mismatch.getDaysToSettlement() <= URGENT_DAYS)
				.count();
		BigDecimal money = notFixed.stream()
				.map(MismatchEntity::getMoneyAffected)
				.reduce(BigDecimal.ZERO, BigDecimal::add);
		return new RunSummary(mismatches.size(), urgent, mismatches.size() - notFixed.size(),
				money.toPlainString());
	}
}
