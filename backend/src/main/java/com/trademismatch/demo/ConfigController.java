package com.trademismatch.demo;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Tells the page whether to show the upload form. */
@RestController
public class ConfigController {

	private final DemoMode demo;

	public ConfigController(DemoMode demo) {
		this.demo = demo;
	}

	@GetMapping("/api/config")
	public Config config() {
		return new Config(demo.isEnabled());
	}

	public record Config(boolean demo) {
	}
}
