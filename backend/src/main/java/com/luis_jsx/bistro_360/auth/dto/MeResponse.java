package com.luis_jsx.bistro_360.auth.dto;

import java.util.List;

public record MeResponse(Long id, String email, String fullName, List<String> roles) {
}
