package com.trademismatch.demo;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Keeps the demo database small. */
@Component
class DemoRuns {

	static final int MAX_RUNS = 500;
	private static final Duration MAX_AGE = Duration.ofHours(24);

	private final JdbcTemplate jdbc;

	DemoRuns(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	/**
	 * Deletes old runs, then refuses if there are still too many. Called before each new run and
	 * not on a timer, because a free host stops the app when nobody is using it.
	 */
	@Transactional(noRollbackFor = ResponseStatusException.class)
	public void makeRoom() {
		Timestamp cutoff = Timestamp.from(Instant.now().minus(MAX_AGE));
		for (String table : new String[] { "trades", "mismatches", "bad_rows" }) {
			jdbc.update("DELETE FROM " + table
					+ " WHERE run_id IN (SELECT id FROM runs WHERE created_at < ?)", cutoff);
		}
		jdbc.update("DELETE FROM runs WHERE created_at < ?", cutoff);

		if (jdbc.queryForObject("SELECT count(*) FROM runs", Integer.class) >= MAX_RUNS) {
			throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
					"The demo is busy right now. Please try again later.");
		}
	}
}
