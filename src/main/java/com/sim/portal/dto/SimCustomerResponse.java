package com.sim.portal.dto;

public record SimCustomerResponse(
        Integer simId,
        String simNumber,
        String serviceNumber,
        String simStatus,
        String customerName
) {
}