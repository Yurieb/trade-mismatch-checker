package com.trademismatch.csv;

/**
 * A rejected row. Line numbers start at 1 and include the header.
 * tradeRef is empty if it couldn't be read.
 */
public record RowError(int lineNumber, String tradeRef, String reason) {
}
