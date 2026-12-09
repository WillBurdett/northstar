package com.northstar.northstar_api.model;

public record Property(
        Long id,
        String titleNumber,
        String addressLine,
        String postcode
) {}