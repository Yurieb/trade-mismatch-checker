package com.trademismatch.runs;

import java.time.LocalDate;
import java.util.List;

import com.trademismatch.csv.Side;

/**
 * The JSON for the records behind a mismatch. A list is empty if the trade is missing from
 * that file, and has more than one entry if it is a duplicate.
 */
public record TradeRecords(List<Row> bank, List<Row> broker) {

	/** Price is text for the same reason as in MismatchResponse. */
	public record Row(
			LocalDate tradeDate,
			LocalDate settlementDate,
			String symbol,
			Side side,
			long quantity,
			String price,
			String currency,
			String counterparty) {
	}

	static TradeRecords of(List<TradeEntity> trades) {
		return new TradeRecords(rowsFrom(FileSource.BANK, trades), rowsFrom(FileSource.BROKER, trades));
	}

	private static List<Row> rowsFrom(FileSource source, List<TradeEntity> trades) {
		return trades.stream()
				.filter(trade -> trade.getSource() == source)
				.map(trade -> new Row(trade.getTradeDate(), trade.getSettlementDate(), trade.getSymbol(),
						trade.getSide(), trade.getQuantity(), trade.getPrice().toPlainString(),
						trade.getCurrency(), trade.getCounterparty()))
				.toList();
	}
}
