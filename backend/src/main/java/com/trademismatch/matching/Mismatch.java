package com.trademismatch.matching;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * One problem found for a trade. field, bankValue and brokerValue are only set for
 * FIELD_DIFFERENT. daysToSettlement is negative if the settlement date has passed.
 */
public record Mismatch(
		String tradeRef,
		MismatchType type,
		String field,
		String bankValue,
		String brokerValue,
		Cause cause,
		LocalDate settlementDate,
		long daysToSettlement,
		BigDecimal moneyAffected) {
}
