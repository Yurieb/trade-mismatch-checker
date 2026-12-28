package com.trademismatch.runs;

import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** One comparison of a bank file and a broker file. */
@Entity
@Table(name = "runs")
public class RunEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	private LocalDate asOf;
	private String bankFileName;
	private String brokerFileName;
	private Instant createdAt;

	/** Required by JPA. */
	protected RunEntity() {
	}

	public RunEntity(LocalDate asOf, String bankFileName, String brokerFileName, Instant createdAt) {
		this.asOf = asOf;
		this.bankFileName = bankFileName;
		this.brokerFileName = brokerFileName;
		this.createdAt = createdAt;
	}

	public Long getId() {
		return id;
	}

	public LocalDate getAsOf() {
		return asOf;
	}

	public String getBankFileName() {
		return bankFileName;
	}

	public String getBrokerFileName() {
		return brokerFileName;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
