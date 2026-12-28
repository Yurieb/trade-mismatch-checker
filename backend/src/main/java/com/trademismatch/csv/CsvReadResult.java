package com.trademismatch.csv;

import java.util.List;

/** Parsed trades plus any rows that failed validation. */
public record CsvReadResult(List<Trade> trades, List<RowError> errors) {
}
