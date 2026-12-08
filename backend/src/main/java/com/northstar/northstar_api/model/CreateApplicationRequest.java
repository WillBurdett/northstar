package com.northstar.northstar_api.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateApplicationRequest(

        @NotNull
        @Positive
        Long applicantId,

        @NotNull
        @Positive
        Long propertyId,

        @NotNull
        @Positive
        Long applicationTypeId,

        @NotBlank
        @Size(max = 150)
        String changedBy,

        @Size(max = 1000)
        String notes

) {}