package com.pawcare.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "reschedule_logs")
public class RescheduleLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "stay_id", nullable = false)
    private Long stayId;
    @Column(name = "old_date", nullable = false)
    private LocalDate oldDate;
    @Column(name = "new_date", nullable = false)
    private LocalDate newDate;
    @Column(name = "days_before", nullable = false)
    private long daysBefore;
    @Column(nullable = false)
    private int fee;
    @Column(name = "performed_on", nullable = false)
    private LocalDate performedOn;

    protected RescheduleLog() {}
    public RescheduleLog(long stayId, LocalDate oldDate, LocalDate newDate, long daysBefore, int fee, LocalDate performedOn) {
        this.stayId = stayId;
        this.oldDate = oldDate;
        this.newDate = newDate;
        this.daysBefore = daysBefore;
        this.fee = fee;
        this.performedOn = performedOn;
    }
    public Long getId() { return id; }
    public Long getStayId() { return stayId; }
    public LocalDate getOldDate() { return oldDate; }
    public LocalDate getNewDate() { return newDate; }
    public long getDaysBefore() { return daysBefore; }
    public int getFee() { return fee; }
    public LocalDate getPerformedOn() { return performedOn; }
}
