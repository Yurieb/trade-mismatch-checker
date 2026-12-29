package com.trademismatch.runs;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class MismatchController {

	private final MismatchService service;

	public MismatchController(MismatchService service) {
		this.service = service;
	}

	@GetMapping("/runs/{runId}/mismatches")
	public List<MismatchResponse> list(@PathVariable Long runId,
			@RequestParam(required = false) MismatchStatus status) {
		return service.find(runId, status).stream().map(MismatchResponse::of).toList();
	}

	@GetMapping("/runs/{runId}/summary")
	public RunSummary summary(@PathVariable Long runId) {
		return service.summarise(runId);
	}

	@GetMapping("/mismatches/{id}/trades")
	public TradeRecords trades(@PathVariable Long id) {
		return service.findTrades(id);
	}

	@PatchMapping("/mismatches/{id}")
	public MismatchResponse update(@PathVariable Long id, @RequestBody MismatchUpdate update) {
		return MismatchResponse.of(service.update(id, update));
	}
}
