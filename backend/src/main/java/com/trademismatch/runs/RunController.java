package com.trademismatch.runs;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.trademismatch.demo.DemoMode;

import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/runs")
public class RunController {

	private final RunService service;
	private final DemoMode demo;

	public RunController(RunService service, DemoMode demo) {
		this.service = service;
		this.demo = demo;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public RunResponse create(@RequestParam MultipartFile bankFile, @RequestParam MultipartFile brokerFile,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOf) throws IOException {
		try (InputStream bank = bankFile.getInputStream(); InputStream broker = brokerFile.getInputStream()) {
			RunEntity run = service.createRun(bankFile.getOriginalFilename(), bank,
					brokerFile.getOriginalFilename(), broker, asOf);
			return toResponse(run);
		}
	}

	@PostMapping("/sample")
	@ResponseStatus(HttpStatus.CREATED)
	public RunResponse createSample(HttpServletRequest request) throws IOException {
		RunEntity run = service.createSampleRun();
		demo.rememberRun(request, run.getId());
		return toResponse(run);
	}

	@GetMapping
	public List<RunResponse> list() {
		return service.findRuns();
	}

	private RunResponse toResponse(RunEntity run) {
		return RunResponse.of(run, service.findBadRows(run.getId()));
	}
}
