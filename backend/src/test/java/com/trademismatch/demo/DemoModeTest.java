package com.trademismatch.demo;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.trademismatch.runs.MismatchRepository;
import com.trademismatch.runs.RunRepository;

/** Uses the Docker database, and each test is rolled back. */
@SpringBootTest(properties = "app.demo=true")
@AutoConfigureMockMvc
@Transactional
class DemoModeTest {

	@Autowired
	private MockMvc api;
	@Autowired
	private RunRepository runs;
	@Autowired
	private MismatchRepository mismatches;
	@Autowired
	private JdbcTemplate jdbc;

	private final MockHttpSession visitor = new MockHttpSession();

	@Test
	void tellsThePageThatThisIsTheDemo() throws Exception {
		api.perform(get("/api/config")).andExpect(jsonPath("$.demo").value(true));
	}

	@Test
	void refusesUploadsAndTheListOfAllRuns() throws Exception {
		api.perform(multipart("/api/runs").file("bankFile", new byte[0]).file("brokerFile", new byte[0])
				.param("asOf", "2026-11-05"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.detail").value(containsString("only uses the sample data")));
		api.perform(get("/api/runs")).andExpect(status().isForbidden());
	}

	@Test
	void aVisitorCanUseTheirOwnRun() throws Exception {
		Long runId = createRun();
		Long mismatchId = firstMismatch(runId);

		api.perform(get("/api/runs/" + runId + "/mismatches").session(visitor))
				.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(50)));
		api.perform(get("/api/runs/" + runId + "/summary").session(visitor)).andExpect(status().isOk());
		api.perform(get("/api/mismatches/" + mismatchId + "/trades").session(visitor))
				.andExpect(status().isOk());
		api.perform(patch("/api/mismatches/" + mismatchId).session(visitor)
				.contentType(MediaType.APPLICATION_JSON).content("{\"status\": \"FIXED\"}"))
				.andExpect(status().isOk());
	}

	@Test
	void aVisitorCannotSeeOrChangeSomeoneElsesRun() throws Exception {
		Long runId = createRun();
		Long mismatchId = firstMismatch(runId);
		MockHttpSession other = new MockHttpSession();

		api.perform(get("/api/runs/" + runId + "/mismatches").session(other)).andExpect(status().isNotFound());
		api.perform(get("/api/runs/" + runId + "/summary").session(other)).andExpect(status().isNotFound());
		api.perform(get("/api/mismatches/" + mismatchId + "/trades").session(other))
				.andExpect(status().isNotFound());
		api.perform(patch("/api/mismatches/" + mismatchId).session(other)
				.contentType(MediaType.APPLICATION_JSON).content("{\"note\": \"hello\"}"))
				.andExpect(status().isNotFound());
		api.perform(get("/api/runs/abc/mismatches").session(other)).andExpect(status().isBadRequest());
	}

	@Test
	void aNewRunDeletesRunsOlderThanADay() throws Exception {
		Long oldRun = createRun();
		Long recentRun = createRun();
		jdbc.update("UPDATE runs SET created_at = now() - interval '25 hours' WHERE id = ?", oldRun);

		createRun();

		assertFalse(exists(oldRun));
		assertTrue(exists(recentRun));
		assertEquals(0, jdbc.queryForObject(
				"SELECT count(*) FROM trades WHERE run_id = ?", Integer.class, oldRun));
	}

	@Test
	void refusesNewRunsWhenTheDatabaseIsFull() throws Exception {
		jdbc.update("""
				INSERT INTO runs (as_of, bank_file_name, broker_file_name, created_at)
				SELECT current_date, 'bank.csv', 'broker.csv', now() FROM generate_series(1, ?)
				""", DemoRuns.MAX_RUNS);

		api.perform(post("/api/runs/sample").session(visitor)).andExpect(status().isTooManyRequests());
	}

	private Long createRun() throws Exception {
		api.perform(post("/api/runs/sample").session(visitor)).andExpect(status().isCreated());
		return runs.findAll(Sort.by(Sort.Direction.DESC, "id")).get(0).getId();
	}

	private Long firstMismatch(Long runId) {
		return mismatches.findByRunIdOrderBySettlementDateAscMoneyAffectedDescIdAsc(runId).get(0).getId();
	}

	private boolean exists(Long runId) {
		return jdbc.queryForObject("SELECT count(*) FROM runs WHERE id = ?", Integer.class, runId) == 1;
	}
}
