package com.sim.portal.dto;

import static com.sim.portal.exception.Messages.INVALID_SIM_DETAILS;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record SimValidationRequest(
        @NotBlank(message = INVALID_SIM_DETAILS) @Pattern(regexp = "\\d{13}", message = INVALID_SIM_DETAILS) String simNumber,
        @NotBlank(message = INVALID_SIM_DETAILS) @Pattern(regexp = "\\d{10}", message = INVALID_SIM_DETAILS) String serviceNumber) { }
