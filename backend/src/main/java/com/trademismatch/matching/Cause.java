package com.trademismatch.matching;

public enum Cause {
	DIGITS_SWAPPED("Two neighbouring digits swapped"),
	EXTRA_OR_MISSING_ZERO("Extra or missing zero"),
	DATE_ONE_DAY_OUT("Date one day out"),
	DAY_MONTH_SWAPPED("Day and month swapped"),
	SIDE_FLIPPED("Buy/sell flipped"),
	UNKNOWN("Unknown, check by hand");

	private final String label;

	Cause(String label) {
		this.label = label;
	}

	public String label() {
		return label;
	}
}
