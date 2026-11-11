package com.luis_jsx.bistro_360.common.ratelimit;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

/**
 * Envoltorio que cachea el cuerpo una única vez para que el filtro de rate
 * limit pueda inspeccionarlo (email del login) sin consumirlo para el
 * controlador downstream.
 */
public final class CachedBodyRequestWrapper extends HttpServletRequestWrapper {

	private final byte[] body;

	public CachedBodyRequestWrapper(HttpServletRequest request) throws IOException {
		super(request);
		this.body = request.getInputStream().readAllBytes();
	}

	public byte[] getBody() {
		return body;
	}

	@Override
	public ServletInputStream getInputStream() {
		return new ServletInputStream() {
			private final InputStream delegate = new ByteArrayInputStream(body);

			@Override
			public int read() throws IOException {
				return delegate.read();
			}

			@Override
			public boolean isFinished() {
				try {
					return delegate.available() == 0;
				} catch (IOException ex) {
					return false;
				}
			}

			@Override
			public boolean isReady() {
				return true;
			}

			@Override
			public void setReadListener(ReadListener listener) {
				throw new UnsupportedOperationException();
			}
		};
	}

	@Override
	public BufferedReader getReader() {
		return new BufferedReader(new InputStreamReader(new ByteArrayInputStream(body), StandardCharsets.UTF_8));
	}
}
