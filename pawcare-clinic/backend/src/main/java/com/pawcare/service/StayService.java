package com.pawcare.service;

import com.pawcare.domain.*;
import com.pawcare.dto.*;
import com.pawcare.repository.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.http.HttpStatus.*;

@Service
@Transactional
public class StayService {
    private static final int CAPACITY = 4;
    private final StayRepository stays;
    private final BookingLockRepository bookingLock;
    private final SystemDate clock;
    private final RescheduleLogRepository logs;

    public StayService(StayRepository stays, BookingLockRepository bookingLock, SystemDate clock, RescheduleLogRepository logs) {
        this.stays = stays;
        this.bookingLock = bookingLock;
        this.clock = clock;
        this.logs = logs;
    }

    @Transactional(readOnly = true)
    public List<StayView> list(String rawPetName, String rawStatus) {
        String name = rawPetName == null ? "" : rawPetName.strip();
        StayStatus status = null;
        if (rawStatus != null && !rawStatus.isEmpty()) {
            try { status = StayStatus.valueOf(rawStatus); }
            catch (IllegalArgumentException exception) { throw new ApiException(BAD_REQUEST, "Invalid status"); }
        }
        List<Stay> result;
        if (status == null) result = name.isEmpty() ? stays.findAllByOrderByIdAsc()
            : stays.findByPetNameContainingIgnoreCaseOrderByIdAsc(name);
        else result = name.isEmpty() ? stays.findByStatusOrderByIdAsc(status)
            : stays.findByPetNameContainingIgnoreCaseAndStatusOrderByIdAsc(name, status);
        return result.stream().map(StayView::from).toList();
    }

    public StayView create(StayRequests.Create request) {
        String petName = name(request.petName(), "petName");
        String ownerName = name(request.ownerName(), "ownerName");
        KennelType type;
        try { type = KennelType.valueOf(request.kennelType() == null ? "" : request.kennelType()); }
        catch (IllegalArgumentException exception) { throw new ApiException(BAD_REQUEST, "kennelType must be SMALL or LARGE"); }
        LocalDate date = clock.parse(request.checkInDate(), "checkInDate");
        requireNotPast(date);
        if (request.nights() == null || request.nights() < 1 || request.nights() > 30) {
            throw new ApiException(BAD_REQUEST, "nights must be an integer from 1 to 30");
        }
        lockWrites();
        requireCapacity(date, type);
        return StayView.from(stays.save(new Stay(petName, ownerName, type, date, request.nights())));
    }

    public StayView cancel(long id) {
        lockWrites();
        Stay stay = find(id);
        requireBooked(stay);
        stay.cancel();
        return StayView.from(stay);
    }

    public RescheduleResponse reschedule(long id, StayRequests.Reschedule request) {
        lockWrites();
        Stay stay = find(id);
        requireBooked(stay);
        LocalDate newDate = clock.parse(request.newDate(), "newDate");
        requireNotPast(newDate);
        LocalDate oldDate = stay.getCheckInDate();
        if (newDate.equals(oldDate)) throw new ApiException(BAD_REQUEST, "New date must differ from the current check-in date");
        if (stay.getRescheduleCount() >= 2) throw new ApiException(CONFLICT, "A stay can be rescheduled at most twice");
        long daysBefore = ChronoUnit.DAYS.between(clock.today(), oldDate);
        if (daysBefore < 0) throw new ApiException(CONFLICT, "Cannot reschedule after the current check-in date");
        requireCapacity(newDate, stay.getKennelType());
        int percent = daysBefore >= 3 ? 0 : daysBefore == 0 ? 30 : 15;
        int fee = (int) ((stay.getTotalPrice() * (long) percent + 50) / 100);
        stay.reschedule(newDate, fee);
        logs.save(new RescheduleLog(id, oldDate, newDate, daysBefore, fee, clock.today()));
        return new RescheduleResponse(StayView.from(stay), fee, historyEntries(id));
    }

    public StayView complete(long id, StayRequests.Complete request) {
        lockWrites();
        Stay stay = find(id);
        requireBooked(stay);
        String code = request == null || request.loyaltyCode() == null ? "" : request.loyaltyCode().strip();
        int discount = 0;
        if (!code.isEmpty()) {
            if (!code.equals("PAW10") || stay.getNights() < 2) {
                throw new ApiException(BAD_REQUEST, "PAW10 is valid only for stays of at least 2 nights");
            }
            discount = Math.min((int) ((stay.getTotalPrice() * 10L + 50) / 100), 100000);
        }
        stay.complete(discount);
        return StayView.from(stay);
    }

    @Transactional(readOnly = true)
    public List<HistoryView> history(long id) {
        find(id);
        return historyEntries(id);
    }

    private List<HistoryView> historyEntries(long id) {
        return logs.findByStayIdOrderByIdAsc(id).stream().map(HistoryView::from).toList();
    }

    private void lockWrites() {
        if (bookingLock.acquire() == null) throw new IllegalStateException("Missing booking lock; initialize database first");
    }

    private Stay find(long id) {
        return stays.findById(id).orElseThrow(() -> new ApiException(NOT_FOUND, "Stay not found"));
    }

    private void requireBooked(Stay stay) {
        if (stay.getStatus() != StayStatus.BOOKED) throw new ApiException(CONFLICT, "Only BOOKED stays can be changed");
    }

    private void requireCapacity(LocalDate date, KennelType type) {
        if (stays.countByCheckInDateAndKennelTypeAndStatus(date, type, StayStatus.BOOKED) >= CAPACITY) {
            throw new ApiException(CONFLICT, "No available " + type + " kennels on " + date);
        }
    }

    private void requireNotPast(LocalDate date) {
        if (date.isBefore(clock.today())) throw new ApiException(BAD_REQUEST, "Date must be on or after " + clock.today());
    }

    private String name(String raw, String field) {
        if (raw == null || raw.isBlank() || raw.strip().length() > 100) {
            throw new ApiException(BAD_REQUEST, field + " must contain 1 to 100 characters");
        }
        return raw.strip();
    }
}
