package com.pawcare.repository;

import com.pawcare.domain.*;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StayRepository extends JpaRepository<Stay, Long> {
    List<Stay> findAllByOrderByIdAsc();
    List<Stay> findByCheckInDate(LocalDate date);
    List<Stay> findByPetNameContainingIgnoreCaseOrderByIdAsc(String petName);
    List<Stay> findByStatusOrderByIdAsc(StayStatus status);
    List<Stay> findByPetNameContainingIgnoreCaseAndStatusOrderByIdAsc(String petName, StayStatus status);
    long countByCheckInDateAndKennelTypeAndStatus(LocalDate date, KennelType type, StayStatus status);
}
