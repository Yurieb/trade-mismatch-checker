package com.trademismatch.sampledata;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

/**
 * Generates 1,000 fake trades with 50 planted errors in the broker file, plus an answer key.
 * Fixed seed, so the output is always the same.
 *
 * Doesn't use any app code, otherwise a shared bug would go unnoticed.
 *
 * Run from backend/:
 * java src/test/java/com/trademismatch/sampledata/SampleDataGenerator.java ../sample-data
 */
public class SampleDataGenerator {

	record SampleData(List<String> bank, List<String> broker, List<String> answerKey) {
	}

	private static final long SEED = 42;
	private static final int TRADE_COUNT = 1000;
	private static final String HEADER =
			"trade_ref,trade_date,settlement_date,symbol,side,quantity,price,currency,counterparty";
	private static final String KEY_HEADER = "trade_ref,type,field,bank_value,broker_value,cause";
	private static final List<String> SYMBOLS =
			List.of("SAP", "SIE", "AIR", "ALV", "BAS", "BMW", "DTE", "MC", "OR", "SAN");
	private static final List<String> COUNTERPARTIES = List.of("Harbour Point Capital", "Kestrel Markets",
			"Linden Brokerage", "Oakbridge Securities", "Marlow, Finch & Co");

	private final Random random = new Random(SEED);
	private final List<Map<String, String>> brokerRows = new ArrayList<>();
	/** Shuffled broker rows that have no error yet. Max one error per trade. */
	private final List<Map<String, String>> untouched = new ArrayList<>();
	private final List<String> answerKey = new ArrayList<>(List.of(KEY_HEADER));

	public static void main(String[] args) throws IOException {
		if (args.length != 1) {
			System.err.println("Please give one folder to write the files to, for example ../sample-data");
			System.exit(1);
		}
		Path folder = Files.createDirectories(Path.of(args[0]));
		SampleData data = new SampleDataGenerator().generate();
		write(folder.resolve("bank.csv"), data.bank());
		write(folder.resolve("broker.csv"), data.broker());
		write(folder.resolve("answer-key.csv"), data.answerKey());
	}

	SampleData generate() {
		List<Map<String, String>> bankRows = new ArrayList<>();
		for (int number = 1; number <= TRADE_COUNT; number++) {
			Map<String, String> trade = randomTrade(number);
			bankRows.add(trade);
			brokerRows.add(new LinkedHashMap<>(trade));
		}
		untouched.addAll(brokerRows);
		Collections.shuffle(untouched, random);

		plantMistakesWithACause();
		plantMistakesWithNoCause();
		plantMissingAndDuplicateTrades();

		// Matching must not rely on row order
		Collections.shuffle(brokerRows, random);
		return new SampleData(toLines(bankRows), toLines(brokerRows), answerKey);
	}

	/** 28 errors */
	private void plantMistakesWithACause() {
		plant(3, "price", "DIGITS_SWAPPED", this::hasDigitsToSwap, this::swapTwoDigits);
		plant(3, "quantity", "DIGITS_SWAPPED", this::hasDigitsToSwap, this::swapTwoDigits);

		plant(2, "quantity", "EXTRA_OR_MISSING_ZERO", value -> true, value -> value + "0");
		plant(2, "quantity", "EXTRA_OR_MISSING_ZERO", value -> value.endsWith("0"),
				value -> value.substring(0, value.length() - 1));
		plant(2, "price", "EXTRA_OR_MISSING_ZERO", value -> value.endsWith(".00"),
				value -> value.replace(".", "0."));

		plant(2, "settlement_date", "DATE_ONE_DAY_OUT", value -> true, value -> moveDays(value, 1));
		plant(2, "settlement_date", "DATE_ONE_DAY_OUT", value -> true, value -> moveDays(value, -1));
		plant(2, "trade_date", "DATE_ONE_DAY_OUT", value -> true, value -> moveDays(value, 1));

		plant(3, "settlement_date", "DAY_MONTH_SWAPPED", this::canSwapDayAndMonth, this::swapDayAndMonth);
		plant(2, "trade_date", "DAY_MONTH_SWAPPED", this::canSwapDayAndMonth, this::swapDayAndMonth);

		plant(5, "side", "SIDE_FLIPPED", value -> true, value -> value.equals("BUY") ? "SELL" : "BUY");
	}

	/** 12 errors that no cause rule should match */
	private void plantMistakesWithNoCause() {
		plant(3, "price", "UNKNOWN", value -> true, value -> unrelatedNumber(value, this::randomPrice));
		plant(2, "quantity", "UNKNOWN", value -> true, value -> unrelatedNumber(value, this::randomQuantity));
		plant(3, "symbol", "UNKNOWN", value -> true, value -> pickAnother(SYMBOLS, value));
		plant(3, "counterparty", "UNKNOWN", value -> true, value -> pickAnother(COUNTERPARTIES, value));
		plant(1, "settlement_date", "UNKNOWN", value -> true, value -> moveDays(value, 4));
	}

	/** 10 errors. No values to compare, so the cause is UNKNOWN. */
	private void plantMissingAndDuplicateTrades() {
		for (int i = 0; i < 4; i++) {
			Map<String, String> row = untouched.remove(0);
			brokerRows.remove(row);
			answerKey.add(row.get("trade_ref") + ",MISSING_FROM_BROKER,,,,UNKNOWN");
		}
		for (int i = 1; i <= 3; i++) {
			Map<String, String> row = randomTrade(TRADE_COUNT + i);
			brokerRows.add(row);
			answerKey.add(row.get("trade_ref") + ",MISSING_FROM_BANK,,,,UNKNOWN");
		}
		for (int i = 0; i < 3; i++) {
			Map<String, String> row = untouched.remove(0);
			brokerRows.add(new LinkedHashMap<>(row));
			answerKey.add(row.get("trade_ref") + ",DUPLICATE_IN_BROKER,,,,UNKNOWN");
		}
	}

	/** Changes one field in the given number of trades and logs each change in the answer key. */
	private void plant(int count, String field, String cause, Predicate<String> isSuitable,
			UnaryOperator<String> makeMistake) {
		for (int i = 0; i < count; i++) {
			Map<String, String> row = untouched.stream()
					.filter(candidate -> isSuitable.test(candidate.get(field)))
					.findFirst()
					.orElseThrow();
			untouched.remove(row);
			String bankValue = row.get(field);
			String brokerValue = makeMistake.apply(bankValue);
			row.put(field, brokerValue);
			answerKey.add(String.join(",", row.get("trade_ref"), "FIELD_DIFFERENT", field,
					quote(bankValue), quote(brokerValue), cause));
		}
	}

	private Map<String, String> randomTrade(int number) {
		LocalDate tradeDate = LocalDate.of(2026, 11, 2);
		for (int days = random.nextInt(20); days > 0; days--) {
			tradeDate = nextWorkingDay(tradeDate);
		}
		LocalDate settlementDate = nextWorkingDay(nextWorkingDay(tradeDate));

		Map<String, String> row = new LinkedHashMap<>();
		row.put("trade_ref", "T%05d".formatted(number));
		row.put("trade_date", tradeDate.toString());
		row.put("settlement_date", settlementDate.toString());
		row.put("symbol", pick(SYMBOLS));
		row.put("side", random.nextBoolean() ? "BUY" : "SELL");
		row.put("quantity", randomQuantity());
		row.put("price", randomPrice());
		row.put("currency", "EUR");
		row.put("counterparty", pick(COUNTERPARTIES));
		return row;
	}

	/** 10 to 5,000 in steps of 10 */
	private String randomQuantity() {
		return String.valueOf((random.nextInt(500) + 1) * 10);
	}

	/** 5.00 to 499.99, roughly 10% whole euro amounts */
	private String randomPrice() {
		int cents = 500 + random.nextInt(49_500);
		if (random.nextInt(10) == 0) {
			cents = cents / 100 * 100;
		}
		return BigDecimal.valueOf(cents, 2).toPlainString();
	}

	/** The non-zero digits must differ, or it could pass as a digit swap or extra zero. */
	private String unrelatedNumber(String old, Supplier<String> newNumber) {
		String result = newNumber.get();
		while (sortedDigitsWithoutZeros(result).equals(sortedDigitsWithoutZeros(old))) {
			result = newNumber.get();
		}
		return result;
	}

	private String sortedDigitsWithoutZeros(String number) {
		return number.chars().filter(c -> c >= '1' && c <= '9').sorted()
				.mapToObj(Character::toString).collect(Collectors.joining());
	}

	private boolean hasDigitsToSwap(String number) {
		return !swapPositions(number).isEmpty();
	}

	private String swapTwoDigits(String number) {
		int position = pick(swapPositions(number));
		char[] characters = number.toCharArray();
		char first = characters[position];
		characters[position] = characters[position + 1];
		characters[position + 1] = first;
		return new String(characters);
	}

	/** Indexes where a digit can swap with the next one. Skips zeros to avoid values like 010. */
	private List<Integer> swapPositions(String number) {
		List<Integer> positions = new ArrayList<>();
		for (int i = 0; i < number.length() - 1; i++) {
			char left = number.charAt(i);
			char right = number.charAt(i + 1);
			if (left != right && left >= '1' && left <= '9' && right >= '1' && right <= '9') {
				positions.add(i);
			}
		}
		return positions;
	}

	private String moveDays(String date, int days) {
		return LocalDate.parse(date).plusDays(days).toString();
	}

	private boolean canSwapDayAndMonth(String text) {
		LocalDate date = LocalDate.parse(text);
		return date.getDayOfMonth() <= 12 && date.getDayOfMonth() != date.getMonthValue();
	}

	private String swapDayAndMonth(String text) {
		LocalDate date = LocalDate.parse(text);
		return LocalDate.of(date.getYear(), date.getDayOfMonth(), date.getMonthValue()).toString();
	}

	private LocalDate nextWorkingDay(LocalDate date) {
		LocalDate next = date.plusDays(1);
		while (next.getDayOfWeek() == DayOfWeek.SATURDAY || next.getDayOfWeek() == DayOfWeek.SUNDAY) {
			next = next.plusDays(1);
		}
		return next;
	}

	private <T> T pick(List<T> options) {
		return options.get(random.nextInt(options.size()));
	}

	private String pickAnother(List<String> options, String old) {
		return pick(options.stream().filter(option -> !option.equals(old)).toList());
	}

	private static List<String> toLines(List<Map<String, String>> rows) {
		List<String> lines = new ArrayList<>(List.of(HEADER));
		for (Map<String, String> row : rows) {
			lines.add(row.values().stream().map(SampleDataGenerator::quote).collect(Collectors.joining(",")));
		}
		return lines;
	}

	private static String quote(String value) {
		return value.contains(",") ? "\"" + value + "\"" : value;
	}

	private static void write(Path file, List<String> lines) throws IOException {
		Files.writeString(file, String.join("\n", lines) + "\n");
		System.out.println("Wrote " + file + " (" + (lines.size() - 1) + " rows)");
	}
}
