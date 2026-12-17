package com.pawcare.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "stays")
public class Stay {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "pet_name", nullable = false, length = 100)
    private String petName;
    @Column(name = "owner_name", nullable = false, length = 100)
    private String ownerName;
    @Enumerated(EnumType.STRING) @Column(name = "kennel_type", nullable = false, length = 10)
    private KennelType kennelType;
    @Column(name = "check_in_date", nullable = false)
    private LocalDate checkInDate;
    @Column(nullable = false)
    private int nights;
    @Column(name = "total_price", nullable = false)
    private int totalPrice;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private StayStatus status;
    @Column(name = "reschedule_count", nullable = false)
    private int rescheduleCount;
    @Column(name = "total_fee", nullable = false)
    private int totalFee;
    @Column(nullable = false)
    private int discount;
    @Column(name = "final_amount")
    private Integer finalAmount;

    protected Stay() {}

    public Stay(String petName, String ownerName, KennelType kennelType, LocalDate checkInDate, int nights) {
        this.petName = petName;
        this.ownerName = ownerName;
        this.kennelType = kennelType;
        this.checkInDate = checkInDate;
        this.nights = nights;
        this.totalPrice = kennelType.getPricePerNight() * nights;
        this.status = StayStatus.BOOKED;
    }

    public void cancel() { status = StayStatus.CANCELLED; }
    public void reschedule(LocalDate newDate, int fee) {
        checkInDate = newDate;
        rescheduleCount++;
        totalFee += fee;
    }
    public void complete(int discount) {
        this.discount = discount;
        this.finalAmount = totalPrice + totalFee - discount;
        this.status = StayStatus.COMPLETED;
    }
    public Long getId() { return id; }
    public String getPetName() { return petName; }
    public String getOwnerName() { return ownerName; }
    public KennelType getKennelType() { return kennelType; }
    public LocalDate getCheckInDate() { return checkInDate; }
    public int getNights() { return nights; }
    public int getTotalPrice() { return totalPrice; }
    public StayStatus getStatus() { return status; }
    public int getRescheduleCount() { return rescheduleCount; }
    public int getTotalFee() { return totalFee; }
    public int getDiscount() { return discount; }
    public Integer getFinalAmount() { return finalAmount; }
}
