package com.example.kottabi.Config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.kottabi.config.JsonAuthenticationEntryPoint;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.InsufficientAuthenticationException;

class JsonAuthenticationEntryPointTest {

	@Test
	void answers401WithTheApiErrorShape() throws Exception {
		MockHttpServletResponse response = new MockHttpServletResponse();

		new JsonAuthenticationEntryPoint().commence(
			new MockHttpServletRequest("GET", "/api/stats"),
			response,
			new InsufficientAuthenticationException("Full authentication is required")
		);

		assertEquals(401, response.getStatus());
		assertTrue(response.getContentType().startsWith("application/json"));
		String body = response.getContentAsString();
		assertTrue(body.contains("\"status\":401"), body);
		assertTrue(body.contains("\"error\":\"Unauthorized\""), body);
		assertTrue(body.contains("expiré"), "UTF-8 message: " + body);
	}
}
