package com.pawcare.dto;

import com.pawcare.domain.RescheduleLog;
import java.time.LocalDate;

public record HistoryView(Long id, Long stayId, LocalDate oldDate, LocalDate newDate,
                          long daysBefore, int fee, LocalDate performedOn) {
    public static HistoryView from(RescheduleLog log) {
        return new HistoryView(log.getId(), log.getStayId(), log.getOldDate(), log.getNewDate(),
            log.getDaysBefore(), log.getFee(), log.getPerformedOn());
    }
}
