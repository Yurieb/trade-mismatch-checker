package com.trademismatch.runs;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Sort;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/** POST and GET /api/runs. Uses the Docker database, and each test is rolled back. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RunApiTest {

	private static final String HEADER =
			"trade_ref,trade_date,settlement_date,symbol,side,quantity,price,currency,counterparty\n";
	private static final String GOOD_ROW = "T1,2026-03-02,2026-03-04,SAP,BUY,100,10.50,EUR,Alpha\n";
	private static final String USD_ROW = "T2,2026-03-02,2026-03-04,SAP,BUY,100,10.50,USD,Alpha\n";

	@Autowired
	private MockMvc api;
	@Autowired
	private RunRepository runs;

	@Test
	void createsARunAndReportsBadRows() throws Exception {
		upload(HEADER + GOOD_ROW + USD_ROW, HEADER + GOOD_ROW, "2026-03-02")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.asOf").value("2026-03-02"))
				.andExpect(jsonPath("$.bankFileName").value("bank.csv"))
				.andExpect(jsonPath("$.brokerFileName").value("broker.csv"))
				.andExpect(jsonPath("$.badRows", hasSize(1)))
				.andExpect(jsonPath("$.badRows[0].source").value("BANK"))
				.andExpect(jsonPath("$.badRows[0].lineNumber").value(3))
				.andExpect(jsonPath("$.badRows[0].reason").value(containsString("only EUR")));
	}

	@Test
	void demoModeIsOffUnlessItIsTurnedOn() throws Exception {
		api.perform(get("/api/config")).andExpect(jsonPath("$.demo").value(false));
	}

	@Test
	void createsARunFromTheSampleFiles() throws Exception {
		api.perform(post("/api/runs/sample"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.asOf").value("2026-11-05"))
				.andExpect(jsonPath("$.bankFileName").value("bank.csv"))
				.andExpect(jsonPath("$.badRows", hasSize(0)));

		Long id = runs.findAll(Sort.by(Sort.Direction.DESC, "id")).get(0).getId();
		api.perform(get("/api/runs/" + id + "/mismatches"))
				.andExpect(jsonPath("$", hasSize(50)));
	}

	@Test
	void listsRunsNewestFirstWithTheirOwnBadRows() throws Exception {
		upload(HEADER + USD_ROW, HEADER, "2026-03-02");
		upload(HEADER + GOOD_ROW, HEADER + GOOD_ROW, "2026-03-03");

		api.perform(get("/api/runs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].asOf").value("2026-03-03"))
				.andExpect(jsonPath("$[0].badRows", hasSize(0)))
				.andExpect(jsonPath("$[1].asOf").value("2026-03-02"))
				.andExpect(jsonPath("$[1].badRows", hasSize(1)));
	}

	@Test
	void reportsARowWithACharacterTheDatabaseCannotStore() throws Exception {
		upload(HEADER + GOOD_ROW.replace("T1", "T\0"), HEADER, "2026-03-02")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.badRows", hasSize(1)))
				.andExpect(jsonPath("$.badRows[0].lineNumber").value(2))
				.andExpect(jsonPath("$.badRows[0].reason").value("The row contains an invalid character"));
	}

	@Test
	void saysWhichFileWasRejected() throws Exception {
		upload(HEADER + GOOD_ROW, "", "2026-03-02")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Broker file: The file is empty"));
	}

	@Test
	void rejectsADateThatIsNotReal() throws Exception {
		upload(HEADER, HEADER, "2026-02-30")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("'2026-02-30' is not a valid value for asOf"));
	}

	@Test
	void rejectsAMissingFile() throws Exception {
		api.perform(multipart("/api/runs").file(file("bankFile", "bank.csv", HEADER)).param("asOf", "2026-03-02"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value(containsString("brokerFile")));
	}

	private ResultActions upload(String bank, String broker, String asOf) throws Exception {
		return api.perform(multipart("/api/runs")
				.file(file("bankFile", "bank.csv", bank))
				.file(file("brokerFile", "broker.csv", broker))
				.param("asOf", asOf));
	}

	private MockMultipartFile file(String part, String name, String text) {
		return new MockMultipartFile(part, name, "text/csv", text.getBytes(StandardCharsets.UTF_8));
	}
}
