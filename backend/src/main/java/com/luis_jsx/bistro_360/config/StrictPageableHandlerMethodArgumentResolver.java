package com.luis_jsx.bistro_360.config;

import org.springframework.core.MethodParameter;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.ModelAndViewContainer;

import com.luis_jsx.bistro_360.common.error.InvalidPageSizeException;
import com.luis_jsx.bistro_360.common.error.InvalidSortException;

public class StrictPageableHandlerMethodArgumentResolver extends PageableHandlerMethodArgumentResolver {

	private static final int MIN_PAGE_SIZE = 1;
	private static final int MAX_PAGE_SIZE = 100;

	@Override
	public Pageable resolveArgument(MethodParameter methodParameter, ModelAndViewContainer mavContainer,
			NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
		validatePageSize(webRequest);
		try {
			return super.resolveArgument(methodParameter, mavContainer, webRequest, binderFactory);
		} catch (IllegalArgumentException ex) {
			throw new InvalidSortException("Invalid sort parameter", ex);
		}
	}

	private void validatePageSize(NativeWebRequest webRequest) {
		String value = webRequest.getParameter(getSizeParameterName());
		if (!StringUtils.hasText(value)) {
			return;
		}
		try {
			int size = Integer.parseInt(value);
			if (size < MIN_PAGE_SIZE || size > MAX_PAGE_SIZE) {
				throw new InvalidPageSizeException(value);
			}
		} catch (NumberFormatException ex) {
			throw new InvalidPageSizeException(value);
		}
	}
}
