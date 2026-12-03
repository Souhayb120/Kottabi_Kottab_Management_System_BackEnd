package com.example.kottabi.services.ServiceImp;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.kottabi.Exceptions.GlobalExceptionHandler;
import com.example.kottabi.controller.PageLimits;
import com.example.kottabi.controller.ProgressionController;
import com.example.kottabi.services.ProgressionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** Each page/size is a separate cache entry, so list endpoints refuse sizes above PageLimits.MAX_SIZE. */
class PageSizeLimitTest {

	private ProgressionService service;
	private MockMvc mvc;

	@BeforeEach
	void setUp() {
		service = mock(ProgressionService.class);
		when(service.consulterProgressions(anyInt(), anyInt())).thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 10), 0));
		mvc = MockMvcBuilders.standaloneSetup(new ProgressionController(service))
			.setControllerAdvice(new GlobalExceptionHandler())
			.build();
	}

	@Test
	void sizeAboveTheLimitIsRejected() throws Exception {
		mvc.perform(get("/api/progressions").param("size", String.valueOf(PageLimits.MAX_SIZE + 1)))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.message", containsString("size")));
		verify(service, never()).consulterProgressions(anyInt(), anyInt());
	}

	@Test
	void sizeAtTheLimitIsAccepted() throws Exception {
		mvc.perform(get("/api/progressions").param("size", String.valueOf(PageLimits.MAX_SIZE)))
			.andExpect(status().isOk());
		verify(service).consulterProgressions(0, PageLimits.MAX_SIZE);
	}
}
