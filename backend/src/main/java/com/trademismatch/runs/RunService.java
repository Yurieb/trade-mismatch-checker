package com.trademismatch.runs;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.core.io.ClassPathResource;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.trademismatch.csv.CsvFileException;
import com.trademismatch.csv.CsvReadResult;
import com.trademismatch.csv.CsvTradeReader;
import com.trademismatch.csv.RowError;
import com.trademismatch.matching.TradeMatcher;

/** Reads the two files, compares them and saves the result. */
@Service
public class RunService {

	/** The sample trades settle from 2026-11-04, so on this date the first few are urgent. */
	private static final LocalDate SAMPLE_AS_OF = LocalDate.of(2026, 11, 5);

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
		CsvReadResult bank = read("Bank file", bankFile);
		CsvReadResult broker = read("Broker file", brokerFile);

		RunEntity run = runs.save(new RunEntity(asOf, bankFileName, brokerFileName, Instant.now()));
		mismatches.saveAll(matcher.match(bank, broker, asOf).stream()
				.map(mismatch -> new MismatchEntity(run, mismatch))
				.toList());
		saveBadRows(run, FileSource.BANK, bank.errors());
		saveBadRows(run, FileSource.BROKER, broker.errors());
		return run;
	}

	/** Compares the sample files that are packaged with the app. */
	@Transactional(rollbackFor = IOException.class)
	public RunEntity createSampleRun() throws IOException {
		try (InputStream bank = new ClassPathResource("sample-data/bank.csv").getInputStream();
				InputStream broker = new ClassPathResource("sample-data/broker.csv").getInputStream()) {
			return createRun("bank.csv", bank, "broker.csv", broker, SAMPLE_AS_OF);
		}
	}

	public List<BadRowEntity> findBadRows(Long runId) {
		return badRows.findByRunIdOrderBySourceAscLineNumberAsc(runId);
	}

	/** Newest first. Loads all the bad rows in one query instead of one query per run. */
	@Transactional(readOnly = true)
	public List<RunResponse> findRuns() {
		Map<Long, List<BadRowEntity>> badRowsByRun = badRows.findAllByOrderBySourceAscLineNumberAsc().stream()
				.collect(Collectors.groupingBy(row -> row.getRun().getId()));
		return runs.findAll(Sort.by(Sort.Direction.DESC, "id")).stream()
				.map(run -> RunResponse.of(run, badRowsByRun.getOrDefault(run.getId(), List.of())))
				.toList();
	}

	/** Adds which file was rejected to the error message. */
	private CsvReadResult read(String label, InputStream file) throws IOException {
		try {
			return reader.read(file);
		} catch (CsvFileException e) {
			throw new CsvFileException(label + ": " + e.getMessage());
		}
	}

	private void saveBadRows(RunEntity run, FileSource source, List<RowError> errors) {
		badRows.saveAll(errors.stream()
				.map(error -> new BadRowEntity(run, source, error))
				.toList());
	}
}
