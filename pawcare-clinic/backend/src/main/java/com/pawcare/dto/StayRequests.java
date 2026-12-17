package com.pawcare.dto;

public final class StayRequests {
    private StayRequests() {}
    public record Create(String petName, String ownerName, String kennelType, String checkInDate, Integer nights) {}
    public record Reschedule(String newDate) {}
    public record Complete(String loyaltyCode) {}
}
