package com.pawcare.dto;

import com.pawcare.domain.*;
import java.time.LocalDate;

public record StayView(Long id, String petName, String ownerName, KennelType kennelType,
                       LocalDate checkInDate, int nights, int totalPrice, StayStatus status,
                       int rescheduleCount, int totalFee, int discount, Integer finalAmount) {
    public static StayView from(Stay stay) {
        return new StayView(stay.getId(), stay.getPetName(), stay.getOwnerName(), stay.getKennelType(),
            stay.getCheckInDate(), stay.getNights(), stay.getTotalPrice(), stay.getStatus(),
            stay.getRescheduleCount(), stay.getTotalFee(), stay.getDiscount(), stay.getFinalAmount());
    }
}
