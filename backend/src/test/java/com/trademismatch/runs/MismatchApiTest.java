package com.trademismatch.runs;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;

/** Listing and updating mismatches. Uses the Docker database, and each test is rolled back. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MismatchApiTest {

	private static final String HEADER =
			"trade_ref,trade_date,settlement_date,symbol,side,quantity,price,currency,counterparty\n";

	@Autowired
	private MockMvc api;
	@Autowired
	private RunService runService;
	@Autowired
	private MismatchRepository mismatches;
	@Autowired
	private TradeRepository trades;
	@Autowired
	private EntityManager entityManager;

	private Long runId;
	private Long firstId;

	/** T1 has a different price. T2 is missing from the broker file and settles a day later. */
	@BeforeEach
	void createRun() throws IOException {
		runId = runService.createRun(
				"bank.csv", stream(HEADER
						+ "T1,2026-03-02,2026-03-04,SAP,BUY,100,10.50,EUR,Alpha\n"
						+ "T2,2026-03-03,2026-03-05,SAP,BUY,100,10.50,EUR,Alpha\n"),
				"broker.csv", stream(HEADER
						+ "T1,2026-03-02,2026-03-04,SAP,BUY,100,10.05,EUR,Alpha\n"),
				LocalDate.of(2026, 3, 2)).getId();
		firstId = mismatches.findByRunIdOrderBySettlementDateAscMoneyAffectedDescIdAsc(runId).get(0).getId();
		reloadFromDatabase();
	}

	@Test
	void listsMismatchesMostUrgentFirst() throws Exception {
		list("")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(2)))
				.andExpect(jsonPath("$[0].tradeRef").value("T1"))
				.andExpect(jsonPath("$[0].type").value("FIELD_DIFFERENT"))
				.andExpect(jsonPath("$[0].field").value("price"))
				.andExpect(jsonPath("$[0].bankValue").value("10.50"))
				.andExpect(jsonPath("$[0].brokerValue").value("10.05"))
				.andExpect(jsonPath("$[0].cause").value("Two neighbouring digits swapped"))
				.andExpect(jsonPath("$[0].daysToSettlement").value(2))
				.andExpect(jsonPath("$[0].moneyAffected").value("45.000000"))
				.andExpect(jsonPath("$[0].status").value("OPEN"))
				.andExpect(jsonPath("$[1].tradeRef").value("T2"))
				.andExpect(jsonPath("$[1].type").value("MISSING_FROM_BROKER"));
	}

	@Test
	void filtersByStatus() throws Exception {
		update(firstId, "{\"status\": \"FIXED\"}").andExpect(status().isOk());

		list("?status=FIXED")
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].tradeRef").value("T1"));
		list("?status=OPEN")
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].tradeRef").value("T2"));
		list("?status=INVESTIGATING").andExpect(jsonPath("$", hasSize(0)));
	}

	/** The run is as of 2 March. T1 settles on the 4th and T2 on the 5th, so neither is urgent. */
	@Test
	void summaryLeavesFixedMismatchesOutOfTheMoney() throws Exception {
		summary(runId)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.mismatches").value(2))
				.andExpect(jsonPath("$.urgent").value(0))
				.andExpect(jsonPath("$.fixed").value(0))
				.andExpect(jsonPath("$.moneyAffected").value("1095.000000"));

		update(firstId, "{\"status\": \"FIXED\"}");

		summary(runId)
				.andExpect(jsonPath("$.mismatches").value(2))
				.andExpect(jsonPath("$.fixed").value(1))
				.andExpect(jsonPath("$.moneyAffected").value("1050.000000"));
	}

	/** In the sample files, 7 mismatches settle on or before the day after the as-of date. */
	@Test
	void summaryCountsUrgentMismatchesUntilTheyAreFixed() throws Exception {
		Long sampleId = runService.createSampleRun().getId();
		Long mostUrgent = mismatches.findByRunIdOrderBySettlementDateAscMoneyAffectedDescIdAsc(sampleId)
				.get(0).getId();
		summary(sampleId).andExpect(jsonPath("$.urgent").value(7));

		update(mostUrgent, "{\"status\": \"FIXED\"}");

		summary(sampleId).andExpect(jsonPath("$.urgent").value(6));
	}

	@Test
	void reopeningKeepsTheNote() throws Exception {
		update(firstId, "{\"status\": \"FIXED\", \"note\": \"Broker corrected it\"}")
				.andExpect(jsonPath("$.status").value("FIXED"))
				.andExpect(jsonPath("$.note").value("Broker corrected it"));

		update(firstId, "{\"status\": \"OPEN\"}")
				.andExpect(jsonPath("$.status").value("OPEN"))
				.andExpect(jsonPath("$.note").value("Broker corrected it"));
	}

	@Test
	void changingTheNoteKeepsTheStatus() throws Exception {
		update(firstId, "{\"status\": \"INVESTIGATING\"}");

		update(firstId, "{\"note\": \"Emailed the broker\"}")
				.andExpect(jsonPath("$.status").value("INVESTIGATING"))
				.andExpect(jsonPath("$.note").value("Emailed the broker"));
	}

	@Test
	void showsBothRecordsBehindAMismatch() throws Exception {
		trades(firstId)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.bank", hasSize(1)))
				.andExpect(jsonPath("$.bank[0].tradeDate").value("2026-03-02"))
				.andExpect(jsonPath("$.bank[0].settlementDate").value("2026-03-04"))
				.andExpect(jsonPath("$.bank[0].symbol").value("SAP"))
				.andExpect(jsonPath("$.bank[0].side").value("BUY"))
				.andExpect(jsonPath("$.bank[0].quantity").value(100))
				.andExpect(jsonPath("$.bank[0].price").value("10.50"))
				.andExpect(jsonPath("$.bank[0].currency").value("EUR"))
				.andExpect(jsonPath("$.bank[0].counterparty").value("Alpha"))
				.andExpect(jsonPath("$.broker", hasSize(1)))
				.andExpect(jsonPath("$.broker[0].price").value("10.05"));
	}

	@Test
	void aMissingTradeHasNoBrokerRecord() throws Exception {
		Long missingId = mismatches.findByRunIdOrderBySettlementDateAscMoneyAffectedDescIdAsc(runId)
				.get(1).getId();

		trades(missingId)
				.andExpect(jsonPath("$.bank", hasSize(1)))
				.andExpect(jsonPath("$.broker", hasSize(0)));
	}

	@Test
	void showsEveryCopyOfADuplicateAndDoesNotSaveMatchingTrades() throws Exception {
		String same = "D1,2026-03-02,2026-03-04,SAP,BUY,100,10.50,EUR,Alpha\n";
		String matching = "OK,2026-03-02,2026-03-04,SAP,BUY,100,10.50,EUR,Alpha\n";
		Long id = runService.createRun("bank.csv", stream(HEADER + same + matching),
				"broker.csv", stream(HEADER + same + same + matching), LocalDate.of(2026, 3, 2)).getId();
		reloadFromDatabase();

		trades(mismatches.findByRunIdOrderBySettlementDateAscMoneyAffectedDescIdAsc(id).get(0).getId())
				.andExpect(jsonPath("$.bank", hasSize(1)))
				.andExpect(jsonPath("$.broker", hasSize(2)));
		assertEquals(0, trades.findByRunIdAndTradeRefOrderByIdAsc(id, "OK").size());
	}

	@Test
	void aBlankNoteRemovesTheNote() throws Exception {
		update(firstId, "{\"note\": \"  Emailed the broker  \"}")
				.andExpect(jsonPath("$.note").value("Emailed the broker"));

		update(firstId, "{\"note\": \" \"}").andExpect(jsonPath("$.note").value(nullValue()));
	}

	@Test
	void rejectsANoteThatIsTooLongOrCannotBeStored() throws Exception {
		update(firstId, "{\"note\": \"" + "a".repeat(500) + "\"}").andExpect(status().isOk());
		update(firstId, "{\"note\": \"" + "a".repeat(501) + "\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("A note can have up to 500 characters"));
		update(firstId, "{\"note\": \"a\\u0000b\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("The note contains an invalid character"));
	}

	@Test
	void rejectsAnUnknownStatus() throws Exception {
		list("?status=DONE")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("'DONE' is not a valid value for status"));
		update(firstId, "{\"status\": \"DONE\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value(
						"The request body must be JSON, and status must be OPEN, INVESTIGATING or FIXED"));
	}

	@Test
	void rejectsAnUpdateWithNothingInIt() throws Exception {
		update(firstId, "{}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Send a status, a note or both"));
	}

	@Test
	void returnsNotFoundForUnknownIds() throws Exception {
		api.perform(get("/api/runs/-1/mismatches"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("There is no run -1"));
		summary(-1L).andExpect(status().isNotFound());
		trades(-1L).andExpect(status().isNotFound());
		update(-1L, "{\"status\": \"FIXED\"}")
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("There is no mismatch -1"));
	}

	private ResultActions list(String query) throws Exception {
		return api.perform(get("/api/runs/" + runId + "/mismatches" + query));
	}

	private ResultActions trades(Long id) throws Exception {
		return api.perform(get("/api/mismatches/" + id + "/trades"));
	}

	private ResultActions summary(Long id) throws Exception {
		return api.perform(get("/api/runs/" + id + "/summary"));
	}

	private ResultActions update(Long id, String json) throws Exception {
		ResultActions result = api.perform(patch("/api/mismatches/" + id)
				.contentType(MediaType.APPLICATION_JSON).content(json));
		reloadFromDatabase();
		return result;
	}

	/** Without this, JPA would return the objects it still holds in memory. */
	private void reloadFromDatabase() {
		entityManager.flush();
		entityManager.clear();
	}

	private InputStream stream(String text) {
		return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
	}
}
