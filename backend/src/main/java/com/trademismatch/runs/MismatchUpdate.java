package com.trademismatch.runs;

/** The JSON body of a PATCH. A field that is left out stays as it was. */
public record MismatchUpdate(MismatchStatus status, String note) {
}
