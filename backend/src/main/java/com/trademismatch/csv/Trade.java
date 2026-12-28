package com.trademismatch.csv;

import java.math.BigDecimal;
import java.time.LocalDate;

/** A single trade row from the CSV. */
public record Trade(
		String tradeRef,
		LocalDate tradeDate,
		LocalDate settlementDate,
		String symbol,
		Side side,
		long quantity,
		BigDecimal price,
		String currency,
		String counterparty) {
}
