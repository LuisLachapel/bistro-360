package com.luis_jsx.bistro_360.common.error;

import java.net.URI;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;

@Component
public class ProblemDetailsFactory {

	public ProblemDetail create(HttpStatus status, String code, String detail, WebRequest request) {
		return create(status, code, detail, instance(request));
	}

	public ProblemDetail create(HttpStatus status, String code, String detail, URI instance) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setType(URI.create("about:blank"));
		problem.setInstance(instance);
		problem.setProperty("code", code);
		return problem;
	}

	public URI instance(WebRequest request) {
		if (request instanceof ServletWebRequest servletRequest) {
			return URI.create(servletRequest.getRequest().getRequestURI());
		}
		return URI.create("");
	}

	public void setErrors(ProblemDetail problem, List<FieldErrorDetail> errors) {
		problem.setProperty("errors", List.copyOf(errors));
	}
}
