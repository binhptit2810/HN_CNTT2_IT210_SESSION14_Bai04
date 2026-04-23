package com.attraction.session14_bai04.repository;

import com.attraction.session14_bai04.entity.CartReservation;
import com.attraction.session14_bai04.entity.ReservationStatus;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CartReservationRepository extends JpaRepository<CartReservation, Long> {

    @EntityGraph(attributePaths = {"items", "items.product"})
    Optional<CartReservation> findDetailById(Long id);

    List<CartReservation> findByStatusAndExpiresAtBefore(ReservationStatus status, LocalDateTime now);
}

