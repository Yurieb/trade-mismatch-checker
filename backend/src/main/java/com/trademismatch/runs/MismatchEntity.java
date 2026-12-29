package com.trademismatch.runs;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.trademismatch.matching.Cause;
import com.trademismatch.matching.Mismatch;
import com.trademismatch.matching.MismatchType;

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

/** A saved mismatch. Only the status and note can change. */
@Entity
@Table(name = "mismatches")
public class MismatchEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "run_id")
	private RunEntity run;
	private String tradeRef;
	@Enumerated(EnumType.STRING)
	private MismatchType type;
	private String field;
	private String bankValue;
	private String brokerValue;
	@Enumerated(EnumType.STRING)
	private Cause cause;
	private LocalDate settlementDate;
	private long daysToSettlement;
	private BigDecimal moneyAffected;
	@Enumerated(EnumType.STRING)
	private MismatchStatus status;
	private String note;

	/** Required by JPA. */
	protected MismatchEntity() {
	}

	public MismatchEntity(RunEntity run, Mismatch mismatch) {
		this.run = run;
		this.tradeRef = mismatch.tradeRef();
		this.type = mismatch.type();
		this.field = mismatch.field();
		this.bankValue = mismatch.bankValue();
		this.brokerValue = mismatch.brokerValue();
		this.cause = mismatch.cause();
		this.settlementDate = mismatch.settlementDate();
		this.daysToSettlement = mismatch.daysToSettlement();
		this.moneyAffected = mismatch.moneyAffected();
		this.status = MismatchStatus.OPEN;
	}

	public void setStatus(MismatchStatus status) {
		this.status = status;
	}

	public void setNote(String note) {
		this.note = note;
	}

	public Long getId() {
		return id;
	}

	public RunEntity getRun() {
		return run;
	}

	public String getTradeRef() {
		return tradeRef;
	}

	public MismatchType getType() {
		return type;
	}

	public String getField() {
		return field;
	}

	public String getBankValue() {
		return bankValue;
	}

	public String getBrokerValue() {
		return brokerValue;
	}

	public Cause getCause() {
		return cause;
	}

	public LocalDate getSettlementDate() {
		return settlementDate;
	}

	public long getDaysToSettlement() {
		return daysToSettlement;
	}

	public BigDecimal getMoneyAffected() {
		return moneyAffected;
	}

	public MismatchStatus getStatus() {
		return status;
	}

	public String getNote() {
		return note;
	}
}
