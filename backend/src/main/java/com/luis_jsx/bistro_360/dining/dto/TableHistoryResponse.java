package com.luis_jsx.bistro_360.dining.dto;

public record TableHistoryResponse(
		Long tableId,
		java.util.List<TableOccupancyResponse> occupancy) {
}
