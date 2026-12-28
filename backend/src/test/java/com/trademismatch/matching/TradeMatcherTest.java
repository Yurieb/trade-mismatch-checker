package com.trademismatch.matching;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.trademismatch.csv.CsvReadResult;
import com.trademismatch.csv.RowError;
import com.trademismatch.csv.Side;
import com.trademismatch.csv.Trade;

class TradeMatcherTest {

	private static final LocalDate AS_OF = LocalDate.of(2026, 11, 3);
	private static final CsvReadResult EMPTY = file();

	private final TradeMatcher matcher = new TradeMatcher();

	@Test
	void findsNothingWhenTheTradesAgree() {
		assertEquals(List.of(), matcher.match(file(trade("T1")), file(trade("T1")), AS_OF));
	}

	@Test
	void findsNothingInEmptyFiles() {
		assertEquals(List.of(), matcher.match(EMPTY, EMPTY, AS_OF));
	}

	@Test
	void ignoresRowOrder() {
		assertEquals(List.of(),
				matcher.match(file(trade("T1"), trade("T2")), file(trade("T2"), trade("T1")), AS_OF));
	}

	/** The bank trade is 100 x 10.00, so its full value is 1000.00. */
	@ParameterizedTest
	@CsvSource({
			"trade_date,      2026-11-02, 2026-11-03, DATE_ONE_DAY_OUT, 1000.00",
			"settlement_date, 2026-11-04, 2026-11-05, DATE_ONE_DAY_OUT, 1000.00",
			"symbol,          SAP,        BMW,        UNKNOWN,          1000.00",
			"side,            BUY,        SELL,       SIDE_FLIPPED,     1000.00",
			"quantity,        100,        130,        UNKNOWN,          300.00",
			"price,           10.00,      9.50,       UNKNOWN,          50.00",
			"counterparty,    Kestrel,    Linden,     UNKNOWN,          1000.00",
	})
	void reportsADifferentField(String field, String bankValue, String brokerValue, Cause cause,
			BigDecimal money) {
		List<Mismatch> found = matcher.match(file(trade("T1")), file(tradeWith(field, brokerValue)), AS_OF);

		assertEquals(List.of(new Mismatch("T1", MismatchType.FIELD_DIFFERENT, field, bankValue, brokerValue,
				cause, LocalDate.of(2026, 11, 4), 1, money)), found);
	}

	@Test
	void reportsOneMismatchPerField() {
		Trade broker = trade("T1", "2026-11-04", 130, "9.50");

		List<Mismatch> found = matcher.match(file(trade("T1")), file(broker), AS_OF);

		assertEquals(List.of("quantity", "price"), found.stream().map(Mismatch::field).toList());
	}

	@Test
	void ignoresTrailingZerosInPrices() {
		assertEquals(List.of(), matcher.match(
				file(trade("T1", "2026-11-04", 100, "10.5")),
				file(trade("T1", "2026-11-04", 100, "10.50")), AS_OF));
	}

	@Test
	void reportsMissingTrades() {
		List<Mismatch> found = matcher.match(file(trade("T1")), file(trade("T2")), AS_OF);

		assertEquals(List.of("T1 MISSING_FROM_BROKER 1000.00", "T2 MISSING_FROM_BANK 1000.00"),
				summary(found));
	}

	@Test
	void doesNotCallARejectedRowMissing() {
		CsvReadResult rejected = new CsvReadResult(List.of(), List.of(new RowError(2, "T1", "price is bad")));

		assertEquals(List.of(), matcher.match(file(trade("T1")), rejected, AS_OF));
		assertEquals(List.of(), matcher.match(rejected, file(trade("T1")), AS_OF));
	}

	@Test
	void reportsDuplicatesInEitherFile() {
		assertEquals(List.of("T1 DUPLICATE_IN_BROKER 1000.00"),
				summary(matcher.match(file(trade("T1")), file(trade("T1"), trade("T1")), AS_OF)));
		assertEquals(List.of("T1 DUPLICATE_IN_BANK 1000.00"),
				summary(matcher.match(file(trade("T1"), trade("T1")), file(trade("T1")), AS_OF)));
	}

	@Test
	void stillComparesFieldsWhenTheCopiesAreIdentical() {
		Trade broker = tradeWith("side", "SELL");

		assertEquals(List.of("T1 DUPLICATE_IN_BROKER 1000.00", "T1 FIELD_DIFFERENT 1000.00"),
				summary(matcher.match(file(trade("T1")), file(broker, broker), AS_OF)));
	}

	@Test
	void doesNotCompareFieldsWhenTheCopiesDisagree() {
		assertEquals(List.of("T1 DUPLICATE_IN_BROKER 1000.00"), summary(matcher.match(
				file(trade("T1")), file(trade("T1"), tradeWith("side", "SELL")), AS_OF)));
	}

	@Test
	void sortsBySettlementDateThenLargestMoney() {
		CsvReadResult bank = file(
				trade("LATE", "2026-11-10", 900, "10.00"),
				trade("SOON_SMALL", "2026-11-04", 100, "10.00"),
				trade("SOON_BIG", "2026-11-04", 500, "10.00"));

		List<Mismatch> found = matcher.match(bank, EMPTY, AS_OF);

		assertEquals(List.of("SOON_BIG", "SOON_SMALL", "LATE"),
				found.stream().map(Mismatch::tradeRef).toList());
	}

	@Test
	void breaksTiesByTradeRef() {
		List<Mismatch> found = matcher.match(file(trade("T3"), trade("T1"), trade("T2")), EMPTY, AS_OF);

		assertEquals(List.of("T1", "T2", "T3"), found.stream().map(Mismatch::tradeRef).toList());
	}

	@Test
	void countsDaysFromTheAsOfDate() {
		assertEquals(-2, matcher.match(file(trade("T1")), EMPTY, LocalDate.of(2026, 11, 6))
				.get(0).daysToSettlement());
	}

	private static CsvReadResult file(Trade... trades) {
		return new CsvReadResult(Arrays.asList(trades), List.of());
	}

	private static List<String> summary(List<Mismatch> mismatches) {
		return mismatches.stream().map(m -> m.tradeRef() + " " + m.type() + " " + m.moneyAffected()).toList();
	}

	private static Trade trade(String ref) {
		return trade(ref, "2026-11-04", 100, "10.00");
	}

	private static Trade trade(String ref, String settlementDate, long quantity, String price) {
		return new Trade(ref, LocalDate.of(2026, 11, 2), LocalDate.parse(settlementDate), "SAP", Side.BUY,
				quantity, new BigDecimal(price), "EUR", "Kestrel");
	}

	/** Trade T1 with one field changed. */
	private static Trade tradeWith(String field, String value) {
		Trade t = trade("T1");
		return new Trade("T1",
				field.equals("trade_date") ? LocalDate.parse(value) : t.tradeDate(),
				field.equals("settlement_date") ? LocalDate.parse(value) : t.settlementDate(),
				field.equals("symbol") ? value : t.symbol(),
				field.equals("side") ? Side.valueOf(value) : t.side(),
				field.equals("quantity") ? Long.parseLong(value) : t.quantity(),
				field.equals("price") ? new BigDecimal(value) : t.price(),
				"EUR",
				field.equals("counterparty") ? value : t.counterparty());
	}
}
