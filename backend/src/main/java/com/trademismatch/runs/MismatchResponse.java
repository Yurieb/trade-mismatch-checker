package com.trademismatch.runs;

import java.time.LocalDate;

import com.trademismatch.matching.MismatchType;

/** The JSON for a mismatch. Money is text because JavaScript would round a large number. */
public record MismatchResponse(
		Long id,
		String tradeRef,
		MismatchType type,
		String field,
		String bankValue,
		String brokerValue,
		String cause,
		LocalDate settlementDate,
		long daysToSettlement,
		String moneyAffected,
		MismatchStatus status,
		String note) {

	static MismatchResponse of(MismatchEntity mismatch) {
		return new MismatchResponse(mismatch.getId(), mismatch.getTradeRef(), mismatch.getType(),
				mismatch.getField(), mismatch.getBankValue(), mismatch.getBrokerValue(),
				mismatch.getCause().label(), mismatch.getSettlementDate(), mismatch.getDaysToSettlement(),
				mismatch.getMoneyAffected().toPlainString(), mismatch.getStatus(), mismatch.getNote());
	}
}
