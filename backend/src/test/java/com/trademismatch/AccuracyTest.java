package com.trademismatch;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.junit.jupiter.api.Test;

import com.trademismatch.csv.CsvReadResult;
import com.trademismatch.csv.CsvTradeReader;
import com.trademismatch.matching.Mismatch;
import com.trademismatch.matching.TradeMatcher;

/** Runs the matcher on the sample files and scores it against the answer key. */
class AccuracyTest {

	private static final Path FOLDER = Path.of("../sample-data");

	@Test
	void scoreAgainstTheAnswerKey() throws IOException {
		Map<String, String> expectedCauses = readAnswerKey();
		// The as-of date only changes daysToSettlement, which is not scored
		List<Mismatch> results = new TradeMatcher().match(
				readTrades("bank.csv"), readTrades("broker.csv"), LocalDate.of(2026, 11, 5));

		int found = 0;
		int causesCorrect = 0;
		int falseAlarms = 0;
		for (Mismatch result : results) {
			// remove, so reporting the same mistake twice counts as a false alarm
			String expectedCause = expectedCauses.remove(keyOf(result.tradeRef(), result.type().name(),
					Objects.toString(result.field(), "")));
			if (expectedCause == null) {
				falseAlarms++;
				continue;
			}
			found++;
			if (expectedCause.equals(result.cause().name())) {
				causesCorrect++;
			}
		}
		int planted = found + expectedCauses.size();

		System.out.println("Mistakes found:  " + found + " of " + planted);
		System.out.println("Causes correct:  " + causesCorrect + " of " + found);
		System.out.println("False alarms:    " + falseAlarms);

		assertEquals(Map.of(), expectedCauses, "Mistakes that were missed");
		assertEquals(found, causesCorrect, "Causes correct");
		assertEquals(0, falseAlarms, "False alarms");
	}

	/** Maps each planted mistake to its cause. */
	private Map<String, String> readAnswerKey() throws IOException {
		CSVFormat format = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).get();
		Map<String, String> causes = new HashMap<>();
		try (CSVParser parser = CSVParser.parse(Files.readString(FOLDER.resolve("answer-key.csv")), format)) {
			for (CSVRecord row : parser) {
				causes.put(keyOf(row.get("trade_ref"), row.get("type"), row.get("field")), row.get("cause"));
			}
		}
		return causes;
	}

	private String keyOf(String tradeRef, String type, String field) {
		return tradeRef + " " + type + " " + field;
	}

	private CsvReadResult readTrades(String fileName) throws IOException {
		try (InputStream file = Files.newInputStream(FOLDER.resolve(fileName))) {
			return new CsvTradeReader().read(file);
		}
	}
}
