package com.trademismatch.matching;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CauseFinderTest {

	private final CauseFinder finder = new CauseFinder();

	/** Every case is also checked with the bank and broker values the other way round. */
	@ParameterizedTest
	@CsvSource({
			// digits swapped
			"price,           84.37,      84.73,      DIGITS_SWAPPED",
			"price,           10.5,       10.05,      DIGITS_SWAPPED",
			"quantity,        1770,       7170,       DIGITS_SWAPPED",
			"settlement_date, 2026-11-12, 2026-11-21, DIGITS_SWAPPED",
			// not a swap of neighbours
			"quantity,        123,        321,        UNKNOWN",
			"quantity,        1234,       2143,       UNKNOWN",
			"price,           12.34,      13.24,      UNKNOWN",
			"quantity,        150,        151,        UNKNOWN",

			// one day out, including month and year ends
			"trade_date,      2026-11-02, 2026-11-03, DATE_ONE_DAY_OUT",
			"settlement_date, 2026-11-30, 2026-12-01, DATE_ONE_DAY_OUT",
			"settlement_date, 2026-12-31, 2027-01-01, DATE_ONE_DAY_OUT",
			"settlement_date, 2026-11-04, 2026-11-06, UNKNOWN",

			// day and month swapped
			"trade_date,      2026-11-04, 2026-04-11, DAY_MONTH_SWAPPED",
			"trade_date,      2026-11-04, 2027-04-11, UNKNOWN",

			"side,            BUY,        SELL,       SIDE_FLIPPED",

			"symbol,          SAP,        BMW,        UNKNOWN",
			"counterparty,    Kestrel,    Linden,     UNKNOWN",
			"price,           160.35,     75.48,      UNKNOWN",
	})
	void findsTheCause(String field, String bankValue, String brokerValue, Cause expected) {
		assertEquals(expected, finder.find(field, bankValue, brokerValue));
		assertEquals(expected, finder.find(field, brokerValue, bankValue));
	}
}
