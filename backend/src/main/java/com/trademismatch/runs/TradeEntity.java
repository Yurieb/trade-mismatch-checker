package com.trademismatch.runs;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.trademismatch.csv.Side;
import com.trademismatch.csv.Trade;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** A trade as it was in the file, saved only if it has a mismatch. */
@Entity
@Table(name = "trades")
public class TradeEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "run_id")
	private RunEntity run;
	@Enumerated(EnumType.STRING)
	private FileSource source;
	private String tradeRef;
	private LocalDate tradeDate;
	private LocalDate settlementDate;
	private String symbol;
	@Enumerated(EnumType.STRING)
	private Side side;
	private long quantity;
	private BigDecimal price;
	private String currency;
	private String counterparty;

	/** Required by JPA. */
	protected TradeEntity() {
	}

	public TradeEntity(RunEntity run, FileSource source, Trade trade) {
		this.run = run;
		this.source = source;
		this.tradeRef = trade.tradeRef();
		this.tradeDate = trade.tradeDate();
		this.settlementDate = trade.settlementDate();
		this.symbol = trade.symbol();
		this.side = trade.side();
		this.quantity = trade.quantity();
		this.price = trade.price();
		this.currency = trade.currency();
		this.counterparty = trade.counterparty();
	}

	public FileSource getSource() {
		return source;
	}

	public LocalDate getTradeDate() {
		return tradeDate;
	}

	public LocalDate getSettlementDate() {
		return settlementDate;
	}

	public String getSymbol() {
		return symbol;
	}

	public Side getSide() {
		return side;
	}

	public long getQuantity() {
		return quantity;
	}

	public BigDecimal getPrice() {
		return price;
	}

	public String getCurrency() {
		return currency;
	}

	public String getCounterparty() {
		return counterparty;
	}
}
