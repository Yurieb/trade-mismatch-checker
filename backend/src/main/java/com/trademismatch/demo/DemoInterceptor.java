package com.trademismatch.demo;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

import com.trademismatch.runs.MismatchRepository;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Checks every API call in demo mode. A path that is not listed here is refused. */
class DemoInterceptor implements HandlerInterceptor {

	private final DemoMode demo;
	private final DemoRuns demoRuns;
	private final MismatchRepository mismatches;

	DemoInterceptor(DemoMode demo, DemoRuns demoRuns, MismatchRepository mismatches) {
		this.demo = demo;
		this.demoRuns = demoRuns;
		this.mismatches = mismatches;
	}

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
		String path = (String) request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
		switch (path) {
			case "/api/config" -> { }
			case "/api/runs/sample" -> demoRuns.makeRoom();
			case "/api/runs/{runId}/mismatches", "/api/runs/{runId}/summary" ->
				checkOwner(request, pathId(request, "runId"));
			case "/api/mismatches/{id}", "/api/mismatches/{id}/trades" ->
				checkOwner(request, mismatches.findRunId(pathId(request, "id")).orElse(null));
			default -> throw new ResponseStatusException(HttpStatus.FORBIDDEN,
					"The live demo only uses the sample data. Run the project locally to compare your own files.");
		}
		return true;
	}

	private void checkOwner(HttpServletRequest request, Long runId) {
		if (runId == null || !demo.ownsRun(request, runId)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND,
					"This demo run is no longer available. Please start a new comparison.");
		}
	}

	@SuppressWarnings("unchecked")
	private Long pathId(HttpServletRequest request, String name) {
		Map<String, String> variables = (Map<String, String>) request.getAttribute(
				HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
		try {
			return Long.valueOf(variables.get(name));
		} catch (NumberFormatException e) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The id must be a number");
		}
	}
}
