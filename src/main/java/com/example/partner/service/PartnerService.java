package com.example.partner.service;


import com.example.partner.dto.events.Events;
import com.example.partner.dto.events.EventsResponse;
import com.example.partner.dto.reserve.EventResponse;
import com.example.partner.dto.reserve.ReserveResponse;
import com.example.partner.dto.reserve.Seat;
import com.example.partner.entity.Reservation;
import com.example.partner.repository.ReservationRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class PartnerService {

    private static final Logger logger = LoggerFactory.getLogger(PartnerService.class);
    private final ReservationRepository reservationRepository;
    private final ObjectMapper objectMapper;

    public PartnerService(ReservationRepository reservationRepository, ObjectMapper objectMapper) {
        this.reservationRepository = reservationRepository;
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void clearReservations() {
        logger.debug("Clearing all reservations");
        reservationRepository.deleteAll();
    }

    public EventsResponse getEvents(String jsonPath) {
        logger.debug("Fetching events from json file: {}" + jsonPath);
        try {
            ClassPathResource resource = new ClassPathResource(jsonPath);

            EventsResponse eventsResponse = objectMapper.readValue(resource.getInputStream(), EventsResponse.class);
            logger.debug("Successfully fetched events from json file: {}", eventsResponse);
            return eventsResponse;
        } catch (Exception e) {
            logger.error("Failed to fetch events from json file: " + jsonPath, e);
            throw new RuntimeException("Failed to fetch events from json file: " + jsonPath, e);
        }
    }

     public Optional<Events> getEventById(Long eventId, String jsonPath) {
        logger.debug("Fetching event from json file: {} with eventId: {}", jsonPath, eventId);
        try {
            EventsResponse eventsResponse = getEvents(jsonPath);
            return eventsResponse.getData().stream()
                    .filter(event -> event.getEventId().equals(eventId))
                    .findFirst();
        } catch (Exception e) {
            logger.error("Failed to fetch event from json file: " + jsonPath, e);
            throw new RuntimeException("Failed to fetch event from json file: " + jsonPath, e);
        }
    }

    /**
     * Egy adott esemény lekérése JSON-ból.
     * @param eventId Az esemény azonosítója.
     * @return EventResponse objektum.
     */
    public EventResponse getEvent(Long eventId) {
        logger.debug("Event requested with eventId: {}", eventId);
        try {
            Optional<Events> eventsResponse = getEventById(eventId, "events/getEvents.json");
            if (eventsResponse.isPresent()) {
                String jsonPath = String.format("events/getEvent%d.json", eventId);
                ClassPathResource resource = new ClassPathResource(jsonPath);
                EventResponse eventResponse = objectMapper.readValue(resource.getInputStream(), EventResponse.class);
                logger.debug("Successfully fetched event from json file: {}", eventResponse);
                return eventResponse;
            }
        } catch (Exception e) {
            logger.error("Failed to fetch event from json file: " + eventId, e);
            throw new RuntimeException("Failed to fetch event from json file: " + eventId, e);
        }
        return null;
    }

    /**
     * Szék foglalása egy eseményre.
     * @param eventId Az esemény azonosítója.
     * @param seatId A szék azonosítója.
     * @return ReserveResponse objektum.
     */
    @Transactional
    public ReserveResponse reserve(Long eventId, String seatId) {
        logger.debug("Reserving seat: {} for event: {}", seatId, eventId);

        if(seatId == null || eventId == null) {
            logger.warn("Invalid event or seat, or already booked.");
            throw new IllegalArgumentException("Invalid event or seat, or already booked.");
        }

        StringBuilder sb = new StringBuilder(seatId);
        seatId = sb.toString().toUpperCase();

        EventResponse eventResponse;
        try {
            eventResponse = getEvent(eventId);
            if(eventResponse == null
                    || eventResponse.getData() == null
                    || eventResponse.getData().getSeats() == null
                    || eventResponse.getData().getSeats().isEmpty()) {
                logger.warn("Event {} does not exist: {}", eventId, eventResponse);
                throw new IllegalArgumentException("This Event does not EXIST: " + eventId);
            }
        } catch (Exception e) {
            logger.warn("Event {} does not exist: {}", eventId, e.getMessage());
            throw new IllegalArgumentException("This Event does not EXIST: " + eventId);
        }

        boolean seatExist = false;
        boolean isReserved = false;
        for(Seat seat : eventResponse.getData().getSeats())
            if (seat.getId().equals(seatId)) {
                seatExist = true;
                isReserved = seat.isReserved();
                break;
            }

        if (!seatExist) {
            logger.warn("Seat {} is not exist: {}", seatId);
            throw new IllegalArgumentException("This Seat is NOT EXIST: " + seatId);
        }

        if (isReserved) {
            logger.warn("Seat {} is reserved: {}", seatId);
            throw new IllegalArgumentException("This Seat is ALREADY RESERVED: " + seatId);
        }

        if (reservationRepository.existsByEventIdAndSeatId(eventId, seatId)) {
            logger.warn("Seat {} is already reserved for event: {}", seatId, eventId);
            throw new IllegalArgumentException("This Seat is ALREADY RESERVED FOR THIS EVENT: " + seatId);
        }

        try {
            Reservation reservation = new Reservation();
            reservation.setEventId(eventId);
            reservation.setSeatId(seatId);
            reservation.setCreatedAt(LocalDateTime.now());
            reservationRepository.save(reservation);

            logger.debug("Successfully reserved seat: {} for event: {}", seatId, eventId);
            return new ReserveResponse(true, reservation.getReservationId());
        } catch (Exception e) {
            logger.error("Failed to reserve seat: {} for event: {}", seatId, eventId, e);
            throw new RuntimeException("Failed to reserve seat: " + seatId + " for event: " + eventId, e);
        }
    }
}
