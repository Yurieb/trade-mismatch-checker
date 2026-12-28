package com.trademismatch.matching;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import com.trademismatch.csv.CsvReadResult;
import com.trademismatch.csv.RowError;
import com.trademismatch.csv.Trade;

/** Compares the bank and broker files by trade_ref. */
public class TradeMatcher {

	private static final Comparator<Mismatch> MOST_URGENT_FIRST = Comparator
			.comparing(Mismatch::settlementDate)
			.thenComparing(Mismatch::moneyAffected, Comparator.reverseOrder());

	private final CauseFinder causeFinder = new CauseFinder();

	public List<Mismatch> match(CsvReadResult bank, CsvReadResult broker, LocalDate asOf) {
		Map<String, List<Trade>> bankTrades = groupByRef(bank);
		Map<String, List<Trade>> brokerTrades = groupByRef(broker);
		Set<String> rejectedByBank = rejectedRefs(bank);
		Set<String> rejectedByBroker = rejectedRefs(broker);

		// Sorted refs, so ties always come out in the same order
		Set<String> allRefs = new TreeSet<>(bankTrades.keySet());
		allRefs.addAll(brokerTrades.keySet());

		List<Mismatch> found = new ArrayList<>();
		for (String ref : allRefs) {
			List<Trade> bankCopies = bankTrades.getOrDefault(ref, List.of());
			List<Trade> brokerCopies = brokerTrades.getOrDefault(ref, List.of());

			if (bankCopies.size() > 1) {
				found.add(wholeTrade(MismatchType.DUPLICATE_IN_BANK, bankCopies.get(0), asOf));
			}
			if (brokerCopies.size() > 1) {
				found.add(wholeTrade(MismatchType.DUPLICATE_IN_BROKER, brokerCopies.get(0), asOf));
			}

			if (bankCopies.isEmpty()) {
				// A rejected row is already reported as an error, so the trade isn't missing
				if (!rejectedByBank.contains(ref)) {
					found.add(wholeTrade(MismatchType.MISSING_FROM_BANK, brokerCopies.get(0), asOf));
				}
			} else if (brokerCopies.isEmpty()) {
				if (!rejectedByBroker.contains(ref)) {
					found.add(wholeTrade(MismatchType.MISSING_FROM_BROKER, bankCopies.get(0), asOf));
				}
			} else if (allSame(bankCopies) && allSame(brokerCopies)) {
				found.addAll(compareFields(bankCopies.get(0), brokerCopies.get(0), asOf));
			}
			// If the copies disagree we can't tell which one is right, so only the duplicate is reported
		}
		found.sort(MOST_URGENT_FIRST);
		return found;
	}

	private List<Mismatch> compareFields(Trade bank, Trade broker, LocalDate asOf) {
		BigDecimal tradeValue = valueOf(bank);
		BigDecimal priceEffect = bank.price().subtract(broker.price()).abs()
				.multiply(BigDecimal.valueOf(bank.quantity()));
		BigDecimal quantityEffect = BigDecimal.valueOf(Math.abs(bank.quantity() - broker.quantity()))
				.multiply(bank.price());

		List<Mismatch> found = new ArrayList<>();
		if (!bank.tradeDate().equals(broker.tradeDate())) {
			found.add(field("trade_date", bank.tradeDate(), broker.tradeDate(), tradeValue, bank, asOf));
		}
		if (!bank.settlementDate().equals(broker.settlementDate())) {
			found.add(field("settlement_date", bank.settlementDate(), broker.settlementDate(),
					tradeValue, bank, asOf));
		}
		if (!bank.symbol().equals(broker.symbol())) {
			found.add(field("symbol", bank.symbol(), broker.symbol(), tradeValue, bank, asOf));
		}
		if (bank.side() != broker.side()) {
			found.add(field("side", bank.side(), broker.side(), tradeValue, bank, asOf));
		}
		if (bank.quantity() != broker.quantity()) {
			found.add(field("quantity", bank.quantity(), broker.quantity(), quantityEffect, bank, asOf));
		}
		// compareTo, not equals: equals treats 10.5 and 10.50 as different
		if (bank.price().compareTo(broker.price()) != 0) {
			found.add(field("price", bank.price().toPlainString(), broker.price().toPlainString(),
					priceEffect, bank, asOf));
		}
		if (!bank.currency().equals(broker.currency())) {
			found.add(field("currency", bank.currency(), broker.currency(), tradeValue, bank, asOf));
		}
		if (!bank.counterparty().equals(broker.counterparty())) {
			found.add(field("counterparty", bank.counterparty(), broker.counterparty(),
					tradeValue, bank, asOf));
		}
		return found;
	}

	private Mismatch field(String name, Object bankValue, Object brokerValue, BigDecimal money,
			Trade bank, LocalDate asOf) {
		return new Mismatch(bank.tradeRef(), MismatchType.FIELD_DIFFERENT, name,
				bankValue.toString(), brokerValue.toString(),
				causeFinder.find(name, bankValue.toString(), brokerValue.toString()),
				bank.settlementDate(), daysToSettlement(bank, asOf), money);
	}

	private Mismatch wholeTrade(MismatchType type, Trade trade, LocalDate asOf) {
		return new Mismatch(trade.tradeRef(), type, null, null, null, Cause.UNKNOWN,
				trade.settlementDate(), daysToSettlement(trade, asOf), valueOf(trade));
	}

	private long daysToSettlement(Trade trade, LocalDate asOf) {
		return ChronoUnit.DAYS.between(asOf, trade.settlementDate());
	}

	private BigDecimal valueOf(Trade trade) {
		return trade.price().multiply(BigDecimal.valueOf(trade.quantity()));
	}

	private boolean allSame(List<Trade> copies) {
		return copies.stream().distinct().count() == 1;
	}

	private Map<String, List<Trade>> groupByRef(CsvReadResult file) {
		return file.trades().stream().collect(Collectors.groupingBy(Trade::tradeRef));
	}

	private Set<String> rejectedRefs(CsvReadResult file) {
		return file.errors().stream().map(RowError::tradeRef).collect(Collectors.toSet());
	}
}
