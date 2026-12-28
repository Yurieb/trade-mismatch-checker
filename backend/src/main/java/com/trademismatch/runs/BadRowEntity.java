package com.trademismatch.runs;

import com.trademismatch.csv.RowError;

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

/** A CSV row that failed validation, and which file it came from. */
@Entity
@Table(name = "bad_rows")
public class BadRowEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "run_id")
	private RunEntity run;
	@Enumerated(EnumType.STRING)
	private FileSource source;
	private int lineNumber;
	private String tradeRef;
	private String reason;

	/** Required by JPA. */
	protected BadRowEntity() {
	}

	public BadRowEntity(RunEntity run, FileSource source, RowError error) {
		this.run = run;
		this.source = source;
		this.lineNumber = error.lineNumber();
		this.tradeRef = error.tradeRef();
		this.reason = error.reason();
	}

	public RunEntity getRun() {
		return run;
	}

	public FileSource getSource() {
		return source;
	}

	public int getLineNumber() {
		return lineNumber;
	}

	public String getTradeRef() {
		return tradeRef;
	}

	public String getReason() {
		return reason;
	}
}
