package com.finpilot.budget.dto;

import java.util.UUID;

public record BudgetAlertResponse(UUID id, String category, String type, String thresholdPercent,
                                  String spentPercent, boolean acknowledged) {}
