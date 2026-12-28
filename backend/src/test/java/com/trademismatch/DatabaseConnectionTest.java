package com.trademismatch;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

/** Loads the full Spring context against the Docker database. */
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
