package com.trademismatch.demo;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/** For the public site. Remembers in the session which runs belong to which visitor. */
@Component
public class DemoMode {

	private static final String RUN_IDS = "demoRunIds";

	private final boolean enabled;

	public DemoMode(@Value("${app.demo}") boolean enabled) {
		this.enabled = enabled;
	}

	public boolean isEnabled() {
		return enabled;
	}

	/** Does nothing when demo mode is off. */
	public void rememberRun(HttpServletRequest request, Long runId) {
		if (!enabled) {
			return;
		}
		HttpSession session = request.getSession();
		Set<Long> runIds = runIds(session);
		runIds.add(runId);
		session.setAttribute(RUN_IDS, runIds);
	}

	boolean ownsRun(HttpServletRequest request, Long runId) {
		HttpSession session = request.getSession(false);
		return session != null && runIds(session).contains(runId);
	}

	@SuppressWarnings("unchecked")
	private Set<Long> runIds(HttpSession session) {
		Set<Long> runIds = (Set<Long>) session.getAttribute(RUN_IDS);
		return runIds == null ? ConcurrentHashMap.newKeySet() : runIds;
	}
}
