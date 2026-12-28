package com.trademismatch.matching;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ExtraOrMissingZeroTest {

	private final CauseFinder finder = new CauseFinder();

	@ParameterizedTest
	@CsvSource({
			"quantity, 270,   2700",
			"quantity, 3060,  306",
			"quantity, 105,   1005",
			"price,    52.00, 520.00",
			"price,    52,    520.00",
	})
	void findsAnExtraOrMissingZero(String field, String bankValue, String brokerValue) {
		assertEquals(Cause.EXTRA_OR_MISSING_ZERO, finder.find(field, bankValue, brokerValue));
		assertEquals(Cause.EXTRA_OR_MISSING_ZERO, finder.find(field, brokerValue, bankValue));
	}

	/** Two zeros, another digit changed, an extra digit that isn't zero, a moved decimal point. */
	@ParameterizedTest
	@CsvSource({
			"quantity, 100,   10000",
			"quantity, 270,   2800",
			"quantity, 270,   2570",
			"price,    84.37, 843.70",
	})
	void ignoresOtherDifferences(String field, String bankValue, String brokerValue) {
		assertEquals(Cause.UNKNOWN, finder.find(field, bankValue, brokerValue));
		assertEquals(Cause.UNKNOWN, finder.find(field, brokerValue, bankValue));
	}
}
