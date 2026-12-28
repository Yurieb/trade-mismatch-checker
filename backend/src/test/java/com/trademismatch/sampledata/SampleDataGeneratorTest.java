package com.trademismatch.sampledata;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.junit.jupiter.api.Test;

import com.trademismatch.csv.CsvReadResult;
import com.trademismatch.csv.CsvTradeReader;
import com.trademismatch.sampledata.SampleDataGenerator.SampleData;

class SampleDataGeneratorTest {

	private final SampleData data = new SampleDataGenerator().generate();

	@Test
	void makesTheSameDataEveryTime() {
		assertEquals(data, new SampleDataGenerator().generate());
	}

	@Test
	void theSavedFilesMatchTheGenerator() throws IOException {
		Path folder = Path.of("../sample-data");

		assertEquals(data.bank(), Files.readAllLines(folder.resolve("bank.csv")));
		assertEquals(data.broker(), Files.readAllLines(folder.resolve("broker.csv")));
		assertEquals(data.answerKey(), Files.readAllLines(folder.resolve("answer-key.csv")));
	}

	@Test
	void ourReaderAcceptsEveryRow() throws IOException {
		CsvReadResult bank = readTrades(data.bank());
		CsvReadResult broker = readTrades(data.broker());

		assertEquals(List.of(), bank.errors());
		assertEquals(List.of(), broker.errors());
		assertEquals(1000, bank.trades().size());
		assertEquals(1000 - 4 + 3 + 3, broker.trades().size());
	}

	@Test
	void plants50MistakesInDifferentTrades() throws IOException {
		List<CSVRecord> key = parse(data.answerKey());

		assertEquals(50, key.size());
		assertEquals(50, key.stream().map(row -> row.get("trade_ref")).distinct().count());
	}

	@Test
	void atLeast10ChangedValuesHaveNoObviousCause() throws IOException {
		long count = parse(data.answerKey()).stream()
				.filter(row -> row.get("type").equals("FIELD_DIFFERENT"))
				.filter(row -> row.get("cause").equals("UNKNOWN"))
				.count();

		assertTrue(count >= 10, "Only found " + count);
	}

	/** Diffs the two files directly and checks the result against the answer key. */
	@Test
	void theAnswerKeyListsEveryRealDifferenceAndNothingElse() throws IOException {
		Map<String, List<CSVRecord>> bank = groupByRef(data.bank());
		Map<String, List<CSVRecord>> broker = groupByRef(data.broker());
		TreeSet<String> allRefs = new TreeSet<>(bank.keySet());
		allRefs.addAll(broker.keySet());

		List<String> found = new ArrayList<>();
		for (String ref : allRefs) {
			if (!broker.containsKey(ref)) {
				found.add(ref + " MISSING_FROM_BROKER   ");
			} else if (!bank.containsKey(ref)) {
				found.add(ref + " MISSING_FROM_BANK   ");
			} else {
				if (broker.get(ref).size() > 1) {
					found.add(ref + " DUPLICATE_IN_BROKER   ");
				}
				Map<String, String> bankRow = bank.get(ref).get(0).toMap();
				Map<String, String> brokerRow = broker.get(ref).get(0).toMap();
				for (String field : bankRow.keySet()) {
					if (!bankRow.get(field).equals(brokerRow.get(field))) {
						found.add(String.join(" ", ref, "FIELD_DIFFERENT", field,
								bankRow.get(field), brokerRow.get(field)));
					}
				}
			}
		}

		List<String> expected = parse(data.answerKey()).stream()
				.map(row -> String.join(" ", row.get("trade_ref"), row.get("type"), row.get("field"),
						row.get("bank_value"), row.get("broker_value")))
				.sorted()
				.toList();
		assertEquals(expected, found.stream().sorted().toList());
	}

	private CsvReadResult readTrades(List<String> lines) throws IOException {
		byte[] bytes = String.join("\n", lines).getBytes(StandardCharsets.UTF_8);
		return new CsvTradeReader().read(new ByteArrayInputStream(bytes));
	}

	private Map<String, List<CSVRecord>> groupByRef(List<String> lines) throws IOException {
		return parse(lines).stream().collect(Collectors.groupingBy(row -> row.get("trade_ref")));
	}

	private List<CSVRecord> parse(List<String> lines) throws IOException {
		CSVFormat format = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).get();
		try (CSVParser parser = CSVParser.parse(String.join("\n", lines), format)) {
			return parser.getRecords();
		}
	}
}
