package com.finpilot.budget.dto;

public record CategoryProgressResponse(
        String category,
        String categoryName,
        String limit,
        String rollover,
        String effectiveLimit,
        String spent,
        String remaining,
        String percentUsed,
        String status
) {}
