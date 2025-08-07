package com.example.partner.repository;

import com.example.partner.entity.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    public boolean existsByEventIdAndSeatId(Long eventId, String seatId);
}
