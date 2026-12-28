package com.trademismatch.runs;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.trademismatch.csv.CsvReadResult;
import com.trademismatch.csv.CsvTradeReader;
import com.trademismatch.csv.RowError;
import com.trademismatch.matching.TradeMatcher;

/** Reads the two files, compares them and saves the result. */
@Service
public class RunService {

	private final RunRepository runs;
	private final MismatchRepository mismatches;
	private final BadRowRepository badRows;
	private final CsvTradeReader reader = new CsvTradeReader();
	private final TradeMatcher matcher = new TradeMatcher();

	public RunService(RunRepository runs, MismatchRepository mismatches, BadRowRepository badRows) {
		this.runs = runs;
		this.mismatches = mismatches;
		this.badRows = badRows;
	}

	/** One transaction, so a failure never leaves a half-saved run. */
	@Transactional(rollbackFor = IOException.class)
	public RunEntity createRun(String bankFileName, InputStream bankFile,
			String brokerFileName, InputStream brokerFile, LocalDate asOf) throws IOException {
		CsvReadResult bank = reader.read(bankFile);
		CsvReadResult broker = reader.read(brokerFile);

		RunEntity run = runs.save(new RunEntity(asOf, bankFileName, brokerFileName, Instant.now()));
		mismatches.saveAll(matcher.match(bank, broker, asOf).stream()
				.map(mismatch -> new MismatchEntity(run, mismatch))
				.toList());
		saveBadRows(run, FileSource.BANK, bank.errors());
		saveBadRows(run, FileSource.BROKER, broker.errors());
		return run;
	}

	private void saveBadRows(RunEntity run, FileSource source, List<RowError> errors) {
		badRows.saveAll(errors.stream()
				.map(error -> new BadRowEntity(run, source, error))
				.toList());
	}
}
