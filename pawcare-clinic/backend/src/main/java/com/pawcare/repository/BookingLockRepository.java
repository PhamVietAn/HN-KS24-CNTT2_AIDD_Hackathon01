package com.pawcare.repository;

import com.pawcare.domain.BookingLock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;

public interface BookingLockRepository extends JpaRepository<BookingLock, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select mutex from BookingLock mutex where mutex.id = 1")
    BookingLock acquire();
}
