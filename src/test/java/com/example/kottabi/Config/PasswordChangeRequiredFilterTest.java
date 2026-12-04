package com.example.kottabi.Config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.kottabi.config.PasswordChangeRequiredFilter;
import com.example.kottabi.models.Eleve;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class PasswordChangeRequiredFilterTest {

	@AfterEach
	void clearContext() {
		SecurityContextHolder.clearContext();
	}

	private static void signIn(boolean mustChangePassword) {
		Eleve user = new Eleve();
		user.setUsername("eleve.test");
		user.setMustChangePassword(mustChangePassword);
		SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
	}

	/** Returns the chain, whose request is null when the filter stopped the request. */
	private static MockFilterChain run(String method, String uri, MockHttpServletResponse response) throws Exception {
		MockFilterChain chain = new MockFilterChain();
		new PasswordChangeRequiredFilter().doFilter(new MockHttpServletRequest(method, uri), response, chain);
		return chain;
	}

	@Test
	void flaggedUserIsStoppedEverywhereElse() throws Exception {
		signIn(true);
		MockHttpServletResponse response = new MockHttpServletResponse();

		MockFilterChain chain = run("GET", "/api/eleve/me", response);

		assertNull(chain.getRequest());
		assertEquals(403, response.getStatus());
		assertTrue(response.getContentAsString().contains("\"code\":\"" + PasswordChangeRequiredFilter.CODE + "\""));
	}

	@Test
	void flaggedUserMayChangeThePassword() throws Exception {
		signIn(true);
		assertNotNull(run("PATCH", "/api/auth/changePassword", new MockHttpServletResponse()).getRequest());
	}

	@Test
	void otherUsersAndAnonymousRequestsPass() throws Exception {
		signIn(false);
		assertNotNull(run("GET", "/api/eleve/me", new MockHttpServletResponse()).getRequest());
		SecurityContextHolder.clearContext();
		assertNotNull(run("GET", "/api/stats", new MockHttpServletResponse()).getRequest());
	}
}
