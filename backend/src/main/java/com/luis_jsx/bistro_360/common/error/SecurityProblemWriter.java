package com.luis_jsx.bistro_360.common.error;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class SecurityProblemWriter {

	private final JsonMapper jsonMapper;
	private final ProblemDetailsFactory problems;

	public SecurityProblemWriter(JsonMapper jsonMapper, ProblemDetailsFactory problems) {
		this.jsonMapper = jsonMapper;
		this.problems = problems;
	}

	public void write(HttpServletRequest request, HttpServletResponse response, HttpStatus status, String code,
			String detail) throws IOException {
		ProblemDetail problem = problems.create(status, code, detail, URI.create(request.getRequestURI()));
		response.setStatus(status.value());
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		jsonMapper.writeValue(response.getOutputStream(), problem);
	}
}
