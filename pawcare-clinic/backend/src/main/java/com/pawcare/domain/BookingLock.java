package com.pawcare.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** One persistent row serializes writes, including bookings on currently empty dates. */
@Entity
@Table(name = "booking_lock")
public class BookingLock {
    @Id private Long id;
    protected BookingLock() {}
}
