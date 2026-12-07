package com.northstar.northstar_api.model;

public record CaseworkerWorkload(
        Long caseworkerId,
        String caseworkerName,
        long applicationCount
) {}