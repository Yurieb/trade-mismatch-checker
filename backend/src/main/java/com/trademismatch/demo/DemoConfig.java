package com.trademismatch.demo;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.trademismatch.runs.MismatchRepository;

/** Only loaded when app.demo is true. */
@Configuration
@ConditionalOnProperty(name = "app.demo", havingValue = "true")
class DemoConfig implements WebMvcConfigurer {

	private final DemoMode demo;
	private final DemoRuns demoRuns;
	private final MismatchRepository mismatches;

	DemoConfig(DemoMode demo, DemoRuns demoRuns, MismatchRepository mismatches) {
		this.demo = demo;
		this.demoRuns = demoRuns;
		this.mismatches = mismatches;
	}

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(new DemoInterceptor(demo, demoRuns, mismatches)).addPathPatterns("/api/**");
	}
}
