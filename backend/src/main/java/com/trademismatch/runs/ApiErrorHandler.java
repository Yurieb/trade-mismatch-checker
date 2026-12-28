package com.trademismatch.runs;

import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.trademismatch.csv.CsvFileException;

/** Turns errors into JSON with the message in "detail". The base class covers the standard Spring errors. */
@RestControllerAdvice
public class ApiErrorHandler extends ResponseEntityExceptionHandler {

	@ExceptionHandler
	public ProblemDetail handleRejectedFile(CsvFileException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
	}

	/** The only JSON body this API accepts is a mismatch update. */
	@Override
	protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException e,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		ProblemDetail body = ProblemDetail.forStatusAndDetail(status,
				"The request body must be JSON, and status must be OPEN, INVESTIGATING or FIXED");
		return handleExceptionInternal(e, body, headers, status, request);
	}

	/** For example a date or status that can't be converted. */
	@Override
	protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException e, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		String name = e instanceof MethodArgumentTypeMismatchException argument
				? argument.getName() : e.getPropertyName();
		ProblemDetail body = ProblemDetail.forStatusAndDetail(status,
				"'" + e.getValue() + "' is not a valid value for " + name);
		return handleExceptionInternal(e, body, headers, status, request);
	}
}
