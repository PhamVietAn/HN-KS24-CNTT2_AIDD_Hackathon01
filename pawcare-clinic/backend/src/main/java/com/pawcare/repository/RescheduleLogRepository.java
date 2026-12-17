package com.pawcare.repository;

import com.pawcare.domain.RescheduleLog;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RescheduleLogRepository extends JpaRepository<RescheduleLog, Long> {
    List<RescheduleLog> findByStayIdOrderByIdAsc(long stayId);
}
