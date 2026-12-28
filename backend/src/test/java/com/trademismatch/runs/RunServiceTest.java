package com.trademismatch.runs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import com.trademismatch.csv.CsvFileException;
import com.trademismatch.csv.CsvReadResult;
import com.trademismatch.csv.CsvTradeReader;
import com.trademismatch.matching.Cause;
import com.trademismatch.matching.Mismatch;
import com.trademismatch.matching.MismatchType;
import com.trademismatch.matching.TradeMatcher;

import jakarta.persistence.EntityManager;

/** Uses the Docker database. Each test is rolled back, so nothing is left behind. */
@SpringBootTest
@Transactional
class RunServiceTest {

	private static final String HEADER =
			"trade_ref,trade_date,settlement_date,symbol,side,quantity,price,currency,counterparty\n";
	private static final LocalDate AS_OF = LocalDate.of(2026, 3, 2);

	@Autowired
	private RunService service;
	@Autowired
	private RunRepository runs;
	@Autowired
	private MismatchRepository mismatches;
	@Autowired
	private BadRowRepository badRows;
	@Autowired
	private EntityManager entityManager;
	@Autowired
	private JdbcTemplate jdbc;

	@Test
	void savesTheRunAndItsMismatch() throws IOException {
		RunEntity run = createRun("T1,2026-03-02,2026-03-04,SAP,BUY,100,10.50,EUR,Alpha\n",
				"T1,2026-03-02,2026-03-04,SAP,BUY,100,10.05,EUR,Alpha\n");

		RunEntity savedRun = runs.findById(run.getId()).orElseThrow();
		assertEquals(AS_OF, savedRun.getAsOf());
		assertEquals("bank.csv", savedRun.getBankFileName());
		assertEquals("broker.csv", savedRun.getBrokerFileName());

		List<MismatchEntity> saved = findMismatches(run);
		assertEquals(1, saved.size());
		MismatchEntity mismatch = saved.get(0);
		assertEquals("T1", mismatch.getTradeRef());
		assertEquals(MismatchType.FIELD_DIFFERENT, mismatch.getType());
		assertEquals("price", mismatch.getField());
		assertEquals("10.50", mismatch.getBankValue());
		assertEquals("10.05", mismatch.getBrokerValue());
		assertEquals(Cause.DIGITS_SWAPPED, mismatch.getCause());
		assertEquals(LocalDate.of(2026, 3, 4), mismatch.getSettlementDate());
		assertEquals(2, mismatch.getDaysToSettlement());
		assertEquals(0, new BigDecimal("45").compareTo(mismatch.getMoneyAffected()));
		assertEquals(MismatchStatus.OPEN, mismatch.getStatus());
		assertNull(mismatch.getNote());
	}

	@Test
	void savesBadRowsWithTheirFileAndLine() throws IOException {
		RunEntity run = createRun("T1,2026-03-02,2026-03-04,SAP,BUY,100,10.50,USD,Alpha\n",
				"T1,2026-03-02,2026-03-04,SAP,HOLD,100,10.50,EUR,Alpha\n");

		List<BadRowEntity> saved = badRows.findByRunIdOrderBySourceAscLineNumberAsc(run.getId());
		assertEquals(2, saved.size());
		assertEquals(FileSource.BANK, saved.get(0).getSource());
		assertEquals(2, saved.get(0).getLineNumber());
		assertEquals("T1", saved.get(0).getTradeRef());
		assertEquals("only EUR trades are supported, but currency was 'USD'", saved.get(0).getReason());
		assertEquals(FileSource.BROKER, saved.get(1).getSource());
	}

	@Test
	void savesTheLargestAllowedAmountExactly() throws IOException {
		RunEntity run = createRun(
				"T1,2026-03-02,2026-03-04,SAP,BUY,999999999999,999999999999.999999,EUR,Alpha\n", "");

		BigDecimal expected = new BigDecimal("999999999999").multiply(new BigDecimal("999999999999.999999"));
		assertEquals(0, expected.compareTo(findMismatches(run).get(0).getMoneyAffected()));
	}

	@Test
	void sampleFilesComeBackInTheMatcherOrder() throws IOException {
		Path bankFile = Path.of("../sample-data/bank.csv");
		Path brokerFile = Path.of("../sample-data/broker.csv");
		RunEntity run;
		try (InputStream bank = Files.newInputStream(bankFile);
				InputStream broker = Files.newInputStream(brokerFile)) {
			run = service.createRun("bank.csv", bank, "broker.csv", broker, AS_OF);
		}
		reloadFromDatabase();

		List<String> expected = new TradeMatcher().match(read(bankFile), read(brokerFile), AS_OF).stream()
				.map(Mismatch::tradeRef)
				.toList();
		assertEquals(50, expected.size());
		assertEquals(expected, findMismatches(run).stream().map(MismatchEntity::getTradeRef).toList());
	}

	@Test
	void fixedMismatchCanBeReopened() throws IOException {
		RunEntity run = createRun("T1,2026-03-02,2026-03-04,SAP,BUY,100,10.50,EUR,Alpha\n", "");

		MismatchEntity mismatch = findMismatches(run).get(0);
		mismatch.setStatus(MismatchStatus.FIXED);
		mismatch.setNote("Broker sent it late");
		reloadFromDatabase();

		mismatch = findMismatches(run).get(0);
		assertEquals(MismatchStatus.FIXED, mismatch.getStatus());
		assertEquals("Broker sent it late", mismatch.getNote());

		mismatch.setStatus(MismatchStatus.OPEN);
		reloadFromDatabase();
		assertEquals(MismatchStatus.OPEN, findMismatches(run).get(0).getStatus());
	}

	@Test
	void databaseRejectsAnUnknownStatus() throws IOException {
		RunEntity run = createRun("T1,2026-03-02,2026-03-04,SAP,BUY,100,10.50,EUR,Alpha\n", "");

		assertThrows(DataIntegrityViolationException.class,
				() -> jdbc.update("UPDATE mismatches SET status = 'DONE' WHERE run_id = ?", run.getId()));
	}

	@Test
	void savesNothingWhenAFileIsRejected() {
		long before = runs.count();

		assertThrows(CsvFileException.class, () -> service.createRun(
				"bank.csv", stream(HEADER), "broker.csv", stream("wrong,header\n"), AS_OF));

		assertEquals(before, runs.count());
	}

	private RunEntity createRun(String bankRows, String brokerRows) throws IOException {
		RunEntity run = service.createRun("bank.csv", stream(HEADER + bankRows),
				"broker.csv", stream(HEADER + brokerRows), AS_OF);
		reloadFromDatabase();
		return run;
	}

	private List<MismatchEntity> findMismatches(RunEntity run) {
		return mismatches.findByRunIdOrderBySettlementDateAscMoneyAffectedDescIdAsc(run.getId());
	}

	/** Without this, JPA would return the objects it still holds in memory. */
	private void reloadFromDatabase() {
		entityManager.flush();
		entityManager.clear();
	}

	private CsvReadResult read(Path file) throws IOException {
		try (InputStream in = Files.newInputStream(file)) {
			return new CsvTradeReader().read(in);
		}
	}

	private InputStream stream(String text) {
		return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
	}
}
