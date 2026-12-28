package com.trademismatch.csv;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;

/** Parses a trade CSV. Invalid rows are returned as errors with their line number. */
public class CsvTradeReader {

	private static final List<String> COLUMNS = List.of("trade_ref", "trade_date", "settlement_date",
			"symbol", "side", "quantity", "price", "currency", "counterparty");

	private static final CSVFormat FORMAT = CSVFormat.DEFAULT.builder()
			.setIgnoreSurroundingSpaces(true)
			.setTrim(true)
			.get();

	public CsvReadResult read(InputStream file) throws IOException {
		// newDecoder() throws on invalid UTF-8. Passing the charset directly would hide it.
		try (BufferedReader reader = new BufferedReader(
				new InputStreamReader(file, StandardCharsets.UTF_8.newDecoder()))) {
			checkHeader(reader.readLine());

			List<Trade> trades = new ArrayList<>();
			List<RowError> errors = new ArrayList<>();
			int lineNumber = 1;
			String line;
			while ((line = reader.readLine()) != null) {
				lineNumber++;
				// PostgreSQL can't store this character in text
				if (line.indexOf('\0') >= 0) {
					errors.add(new RowError(lineNumber, "", "The row contains an invalid character"));
					continue;
				}
				List<String> problems = new ArrayList<>();
				Trade trade = readRow(line, problems);
				if (problems.isEmpty()) {
					trades.add(trade);
				} else {
					errors.add(new RowError(lineNumber, readTradeRef(line), String.join("; ", problems)));
				}
			}
			return new CsvReadResult(trades, errors);
		} catch (CharacterCodingException e) {
			throw new CsvFileException("The file is not saved as UTF-8 text");
		}
	}

	private void checkHeader(String line) {
		if (line == null) {
			throw new CsvFileException("The file is empty");
		}
		// Strip the BOM that Excel adds to UTF-8 files
		String header = line.startsWith("\uFEFF") ? line.substring(1) : line;
		if (!COLUMNS.equals(split(header))) {
			throw new CsvFileException("The first line must be: " + String.join(",", COLUMNS));
		}
	}

	/** Only use the returned trade if problems is still empty. */
	private Trade readRow(String line, List<String> problems) {
		if (line.isBlank()) {
			problems.add("The row is empty");
			return null;
		}
		List<String> values = split(line);
		if (values == null) {
			problems.add("The quotes in this row are broken");
			return null;
		}
		if (values.size() != COLUMNS.size()) {
			problems.add("Expected " + COLUMNS.size() + " columns but found " + values.size());
			return null;
		}

		// Don't reject settlement before trade date. It can come from a swapped day/month,
		// which the matching step needs to see.
		return new Trade(
				readText("trade_ref", values.get(0), problems),
				readDate("trade_date", values.get(1), problems),
				readDate("settlement_date", values.get(2), problems),
				readText("symbol", values.get(3), problems),
				readSide(values.get(4), problems),
				readQuantity(values.get(5), problems),
				readPrice(values.get(6), problems),
				readCurrency(values.get(7), problems),
				readText("counterparty", values.get(8), problems));
	}

	private String readTradeRef(String line) {
		List<String> values = split(line);
		return values == null || values.isEmpty() ? "" : values.get(0);
	}

	/** Returns null if the line has malformed quotes. */
	private List<String> split(String line) {
		try (CSVParser parser = CSVParser.parse(line, FORMAT)) {
			var rows = parser.getRecords();
			return rows.isEmpty() ? List.of() : rows.get(0).toList();
		} catch (IOException | UncheckedIOException e) {
			return null;
		}
	}

	private String readText(String column, String value, List<String> problems) {
		if (value.isEmpty()) {
			problems.add(column + " is missing");
		}
		return value;
	}

	private LocalDate readDate(String column, String value, List<String> problems) {
		try {
			return LocalDate.parse(value);
		} catch (DateTimeParseException e) {
			problems.add(column + " must be a real date like 2026-01-31, but was '" + value + "'");
			return null;
		}
	}

	private Side readSide(String value, List<String> problems) {
		return switch (value) {
			case "BUY" -> Side.BUY;
			case "SELL" -> Side.SELL;
			default -> {
				problems.add("side must be BUY or SELL, but was '" + value + "'");
				yield null;
			}
		};
	}

	private long readQuantity(String value, List<String> problems) {
		if (!value.matches("\\d{1,12}") || Long.parseLong(value) == 0) {
			problems.add("quantity must be a whole number above 0, up to 12 digits, but was '" + value + "'");
			return 0;
		}
		return Long.parseLong(value);
	}

	private BigDecimal readPrice(String value, List<String> problems) {
		if (!value.matches("\\d{1,12}(\\.\\d{1,6})?") || new BigDecimal(value).signum() == 0) {
			problems.add("price must be a number above 0 like 84.37, up to 6 decimals, but was '" + value + "'");
			return null;
		}
		return new BigDecimal(value);
	}

	private String readCurrency(String value, List<String> problems) {
		if (!value.equals("EUR")) {
			problems.add("only EUR trades are supported, but currency was '" + value + "'");
		}
		return value;
	}
}
