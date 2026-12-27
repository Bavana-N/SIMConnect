package com.sim.portal.dto;

import java.time.LocalDate;

public record CustomerSimResponse(
        String uniqueIdNumber,
        String firstName,
        String lastName,
        String emailAddress,
        LocalDate dateOfBirth,
        Integer simId,
        String simNumber,
        String serviceNumber,
        String simStatus,
        String state,
        String idType,
        String address,
        String city,
        String pincode,
        String addressState
) {
}