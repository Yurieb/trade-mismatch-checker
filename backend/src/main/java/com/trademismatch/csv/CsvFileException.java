package com.trademismatch.csv;

/** Thrown when the whole file is rejected, e.g. a bad header. */
public class CsvFileException extends RuntimeException {

	public CsvFileException(String message) {
		super(message);
	}
}
