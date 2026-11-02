package com.luis_jsx.bistro_360.dining.dto;

import com.luis_jsx.bistro_360.common.dto.PageResponse;

public record TableOccupancyListResponse(
		TableOccupancyResponse active,
		PageResponse<TableOccupancyResponse> history) {
}
