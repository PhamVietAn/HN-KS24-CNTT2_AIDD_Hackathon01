package com.pawcare.dto;

import java.util.List;

public record RescheduleResponse(StayView stay, int fee, List<HistoryView> history) {}
