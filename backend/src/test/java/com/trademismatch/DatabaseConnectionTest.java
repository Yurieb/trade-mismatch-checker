package com.trademismatch;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

/** Starts the whole app and talks to the real database, so Docker must be running. */
@SpringBootTest
class DatabaseConnectionTest {

	@Autowired
	private JdbcTemplate jdbc;

	@Test
	void appStartsAndDatabaseAnswers() {
		Integer answer = jdbc.queryForObject("SELECT 1", Integer.class);

		assertEquals(1, answer);
	}
}
