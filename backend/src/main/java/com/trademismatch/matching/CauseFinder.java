package com.trademismatch.matching;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Suggests why two values differ. Returns UNKNOWN unless a rule matches exactly. */
public class CauseFinder {

	public Cause find(String field, String bankValue, String brokerValue) {
		return switch (field) {
			case "side" -> Cause.SIDE_FLIPPED;
			case "trade_date", "settlement_date" -> findDateCause(bankValue, brokerValue);
			case "quantity", "price" -> findNumberCause(bankValue, brokerValue);
			default -> Cause.UNKNOWN;
		};
	}

	private Cause findDateCause(String bankValue, String brokerValue) {
		LocalDate bank = LocalDate.parse(bankValue);
		LocalDate broker = LocalDate.parse(brokerValue);
		if (Math.abs(ChronoUnit.DAYS.between(bank, broker)) == 1) {
			return Cause.DATE_ONE_DAY_OUT;
		}
		if (isDayAndMonthSwapped(bank, broker)) {
			return Cause.DAY_MONTH_SWAPPED;
		}
		return isDigitSwap(bankValue, brokerValue) ? Cause.DIGITS_SWAPPED : Cause.UNKNOWN;
	}

	private Cause findNumberCause(String bankValue, String brokerValue) {
		BigDecimal bank = new BigDecimal(bankValue);
		BigDecimal broker = new BigDecimal(brokerValue);
		// Same number of decimals on both sides, so 10.5 vs 10.05 is compared as 10.50 vs 10.05
		int decimals = Math.max(bank.scale(), broker.scale());
		String bankText = bank.setScale(decimals).toPlainString();
		String brokerText = broker.setScale(decimals).toPlainString();

		if (isDigitSwap(bankText, brokerText)) {
			return Cause.DIGITS_SWAPPED;
		}
		if (isExtraOrMissingZero(bankText, brokerText)) {
			return Cause.EXTRA_OR_MISSING_ZERO;
		}
		return Cause.UNKNOWN;
	}

	private boolean isDayAndMonthSwapped(LocalDate bank, LocalDate broker) {
		return bank.getYear() == broker.getYear()
				&& bank.getDayOfMonth() == broker.getMonthValue()
				&& bank.getMonthValue() == broker.getDayOfMonth();
	}

	/** True if swapping one pair of neighbours in a gives b. */
	private boolean isDigitSwap(String a, String b) {
		if (a.length() != b.length()) {
			return false;
		}
		int i = 0;
		while (i < a.length() && a.charAt(i) == b.charAt(i)) {
			i++;
		}
		// i is now the first position that differs
		return i + 1 < a.length()
				&& a.charAt(i) == b.charAt(i + 1)
				&& a.charAt(i + 1) == b.charAt(i)
				&& a.substring(i + 2).equals(b.substring(i + 2));
	}

	/** True if removing one zero from the longer value gives the shorter one. */
	boolean isExtraOrMissingZero(String a, String b) {
		String longer = a.length() > b.length() ? a : b;
		String shorter = a.length() > b.length() ? b : a;
		for (int i = 0; i < longer.length(); i++) {
			if (longer.charAt(i) == '0') {
				String without = longer.substring(0, i) + longer.substring(i + 1);
				if (without.equals(shorter)) {
					return true;
				}
			}
		}
		return false;
	}
}
