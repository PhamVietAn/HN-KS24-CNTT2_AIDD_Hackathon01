package com.pawcare.service;

import com.pawcare.domain.*;
import com.pawcare.dto.DailyReport;
import com.pawcare.repository.StayRepository;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportService {
    private final StayRepository stays;
    private final SystemDate clock;
    public ReportService(StayRepository stays, SystemDate clock) { this.stays = stays; this.clock = clock; }

    @Transactional(readOnly = true)
    public DailyReport daily(String rawDate) {
        LocalDate date = clock.parse(rawDate, "date");
        // One query gives capacity and revenue a consistent database snapshot.
        List<Stay> dayStays = stays.findByCheckInDate(date);
        var capacity = new EnumMap<KennelType, DailyReport.Capacity>(KennelType.class);
        for (KennelType type : KennelType.values()) {
            long used = dayStays.stream().filter(stay -> stay.getStatus() == StayStatus.BOOKED && stay.getKennelType() == type).count();
            capacity.put(type, new DailyReport.Capacity(used, Math.max(0, 4 - used), 4));
        }
        List<Stay> completed = dayStays.stream().filter(stay -> stay.getStatus() == StayStatus.COMPLETED).toList();
        return new DailyReport(date, capacity, completed.size(),
            completed.stream().mapToLong(Stay::getTotalPrice).sum(),
            completed.stream().mapToLong(Stay::getTotalFee).sum(),
            completed.stream().mapToLong(Stay::getDiscount).sum(),
            completed.stream().mapToLong(Stay::getFinalAmount).sum());
    }
}
