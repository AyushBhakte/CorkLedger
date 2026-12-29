package com.wineshop.repository;

import com.wineshop.entity.DayClosing;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface DayClosingRepository extends JpaRepository<DayClosing, Long> {

    Optional<DayClosing> findByClosingDate(LocalDate closingDate);

    @Query("SELECT d FROM DayClosing d JOIN FETCH d.closedBy ORDER BY d.closingDate DESC")
    List<DayClosing> findAllWithUserOrderByDateDesc();
}
