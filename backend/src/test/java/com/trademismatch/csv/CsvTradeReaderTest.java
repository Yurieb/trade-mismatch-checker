package com.trademismatch.csv;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CsvTradeReaderTest {

	private static final String HEADER =
			"trade_ref,trade_date,settlement_date,symbol,side,quantity,price,currency,counterparty";
	private static final String GOOD_ROW = "T1,2026-11-02,2026-11-04,SAP,BUY,100,84.37,EUR,Kestrel Markets";

	private final CsvTradeReader reader = new CsvTradeReader();

	@Test
	void readsAGoodRow() throws IOException {
		CsvReadResult result = read(HEADER, GOOD_ROW);

		Trade expected = new Trade("T1", LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 4), "SAP",
				Side.BUY, 100, new BigDecimal("84.37"), "EUR", "Kestrel Markets");
		assertEquals(List.of(expected), result.trades());
		assertEquals(List.of(), result.errors());
	}

	@Test
	void keepsACommaInsideQuotes() throws IOException {
		CsvReadResult result = read(HEADER, GOOD_ROW.replace("Kestrel Markets", "\"Marlow, Finch & Co\""));

		assertEquals("Marlow, Finch & Co", result.trades().get(0).counterparty());
	}

	@Test
	void reportsTheLineNumberAndStillReadsTheOtherRows() throws IOException {
		CsvReadResult result = read(HEADER, GOOD_ROW, GOOD_ROW.replace("BUY", "HOLD"), GOOD_ROW);

		assertEquals(2, result.trades().size());
		assertEquals(List.of(new RowError(3, "T1", "side must be BUY or SELL, but was 'HOLD'")), result.errors());
	}

	/** Columns: valid text, invalid replacement, expected part of the error. */
	@ParameterizedTest
	@CsvSource({
			"T1,              '',           trade_ref is missing",
			"2026-11-02,      2026-02-30,   trade_date must be a real date",
			"2026-11-04,      04/11/2026,   settlement_date must be a real date",
			"SAP,             '',           symbol is missing",
			"BUY,             buy,          side must be BUY or SELL",
			"100,             0,            quantity must be a whole number above 0",
			"100,             -5,           quantity must be a whole number above 0",
			"100,             1.5,          quantity must be a whole number above 0",
			"84.37,           0.00,         price must be a number above 0",
			"84.37,           abc,          price must be a number above 0",
			"84.37,           1e5,          price must be a number above 0",
			"EUR,             USD,          only EUR trades are supported",
			"Kestrel Markets, '',           counterparty is missing",
			"',EUR',          '',           Expected 9 columns but found 8",
			"Kestrel Markets, '\"Kestrel',  The quotes in this row are broken",
	})
	void explainsWhyARowIsBad(String good, String bad, String reason) throws IOException {
		CsvReadResult result = read(HEADER, GOOD_ROW.replace(good, bad));

		assertEquals(List.of(), result.trades());
		assertEquals(1, result.errors().size());
		assertEquals(2, result.errors().get(0).lineNumber());
		assertTrue(result.errors().get(0).reason().contains(reason), result.errors().get(0).reason());
	}

	@Test
	void reportsEveryProblemInARow() throws IOException {
		CsvReadResult result = read(HEADER, GOOD_ROW.replace("BUY", "HOLD").replace("EUR", "USD"));

		assertEquals("side must be BUY or SELL, but was 'HOLD'; "
				+ "only EUR trades are supported, but currency was 'USD'", result.errors().get(0).reason());
	}

	@Test
	void reportsAnEmptyRow() throws IOException {
		CsvReadResult result = read(HEADER, "", GOOD_ROW);

		assertEquals(List.of(new RowError(2, "", "The row is empty")), result.errors());
		assertEquals(1, result.trades().size());
	}

	@Test
	void keepsDuplicateTradeRefsForTheMatchingStep() throws IOException {
		assertEquals(2, read(HEADER, GOOD_ROW, GOOD_ROW).trades().size());
	}

	@Test
	void acceptsAFileSavedByExcel() throws IOException {
		assertEquals(1, read("\uFEFF" + HEADER + "\r", GOOD_ROW + "\r").trades().size());
	}

	@Test
	void rejectsAWrongHeader() {
		CsvFileException error = assertThrows(CsvFileException.class,
				() -> read(HEADER.replace("price", "cost"), GOOD_ROW));

		assertEquals("The first line must be: " + HEADER, error.getMessage());
	}

	@Test
	void rejectsAnEmptyFile() {
		CsvFileException error = assertThrows(CsvFileException.class,
				() -> reader.read(new ByteArrayInputStream(new byte[0])));

		assertEquals("The file is empty", error.getMessage());
	}

	@Test
	void rejectsAFileThatIsNotUtf8() {
		byte[] bytes = (HEADER + "\n" + GOOD_ROW.replace("Kestrel", "Müller"))
				.getBytes(StandardCharsets.ISO_8859_1);

		assertThrows(CsvFileException.class, () -> reader.read(new ByteArrayInputStream(bytes)));
	}

	private CsvReadResult read(String... lines) throws IOException {
		byte[] bytes = String.join("\n", lines).getBytes(StandardCharsets.UTF_8);
		return reader.read(new ByteArrayInputStream(bytes));
	}
}
