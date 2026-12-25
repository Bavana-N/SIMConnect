
package com.sim.portal.dto;

import java.time.LocalDate;

public record CustomerSimResponse(
        String firstName,
        String lastName,
        String emailAddress,
        LocalDate dateOfBirth,
        Integer simId,
        String simNumber,
        String serviceNumber,
        String simStatus,
        String state,
        String idType
) {
}
