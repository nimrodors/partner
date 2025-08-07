package com.example.partner.controller;


import com.example.partner.dto.events.Events;
import com.example.partner.dto.events.EventsResponse;
import com.example.partner.dto.reserve.EventResponse;
import com.example.partner.dto.reserve.ReserveRequest;
import com.example.partner.dto.reserve.ReserveResponse;
import com.example.partner.service.PartnerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("partner/")
public class PartnerController {

    private static final Logger logger = LoggerFactory.getLogger(PartnerController.class);
    PartnerService partnerService;

    public PartnerController(PartnerService partnerService) {
        this.partnerService = partnerService;
    }

    @Operation(
            summary = "List All Events.",
            description = "Fetch all events listed int the 'getEvents.json file'",
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Events fetched successfully.",
                            content = @Content(schema = @Schema(implementation = String.class))
                    ),
                    @ApiResponse(responseCode = "500", description = "Internal Server Error. Failed to load data.")
            }
    )
    @GetMapping("getEvents")
    public ResponseEntity<EventsResponse> getEvents() {
        try {
            EventsResponse eventsResponse = partnerService.getEvents("events/getEvents.json");
            logger.info("GET /partner/getEvents: Events fetched successfully.");
            return ResponseEntity.ok(eventsResponse);
        } catch (Exception e) {
            logger.error("GET /partner/getEvents: Failed to fetch events. Error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .build();

        }
    }

    @Operation(
            summary = "Get Event By Id",
            description = "Retrieve a specific event from the 'getEvents.json' file by its ID",
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Event fetched successfully.",
                            content = @Content(schema = @Schema(implementation = Events.class))
                    ),
                    @ApiResponse(
                            responseCode = "404",
                            description = "Event not found"
                    ),
                    @ApiResponse(responseCode = "500",
                    description = "Internal Server Error. Failed to load data.")
            }
    )
    @GetMapping("getEventById")
    public ResponseEntity<?> getEventById(@RequestParam("EventId") Long eventId) {
        logger.info("GET /partner/getEventById: Event fetched successfully.");
        try {
            Optional<Events> event = partnerService.getEventById(eventId, "events/getEvents.json");
            if(event.isPresent()) {
                return ResponseEntity.ok(event.get());
            } else {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Event is Null");
            }

        } catch (Exception e) {
            logger.error("GET /partner/getEventById{} -  Failed to fetch event. Error: {}", eventId, e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error occured while fetching the event");
        }
    }

    @Operation(
            summary = "Fetching Event description.",
            description = "Fetches the details of the given EVENT based on the EventId.",
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Event successfully retrieved.",
                            content = @Content(schema = @Schema(implementation = EventResponse.class))
                    ),
                    @ApiResponse(
                            responseCode = "400",
                            description = "Invalid EventId supplied.",
                            content = @Content(schema = @Schema(implementation = Map.class))
                    ),
                    @ApiResponse(
                            responseCode = "500",
                            description = "INTERNAL SERVER ERROR"
                    )
            }
    )
    @GetMapping("getEventByEventId")
    public ResponseEntity<?> getEvent(@RequestParam("eventId") Long eventId) {
        try {
            EventResponse eventResponse = partnerService.getEvent(eventId);
            logger.info("GET /partner/getEvent: Event fetched successfully.");
            return ResponseEntity.ok(eventResponse);
        } catch (IllegalArgumentException e) {
            logger.error("GET /partner/getEvent: Event not found. Error: {}", e.getMessage());
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("errorCode", 9001);
            error.put("message", "Event not found");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        } catch (Exception e) {
            logger.error("GET /partner/getEvent: Failed to fetch event, because of INTERNAL SERVER ERROR: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @Operation(
            summary = "Reserve a seat for a specific EVENT.",
            description = "Reserves a seat for a specific EVENT based on the EventId and the SeatId.",
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Seat successfully reserved.",
                            content = @Content(schema = @Schema(implementation = ReserveResponse.class))
                    ),
                    @ApiResponse(
                            responseCode = "400",
                            description = "Invalid event or seat, or already booked.",
                            content = @Content(schema = @Schema(implementation = Map.class))),
                    @ApiResponse(
                            responseCode = "500",
                            description = "INTERNAL SERVER ERROR")
            }
    )
    @PostMapping("/reserve")
    public ResponseEntity<?> reserve(@RequestBody ReserveRequest reserveRequest) {
        logger.info("POST /partner/reserve: Reservation requested, eventId: {}, seatId: {}", reserveRequest.getEventId(), reserveRequest.getSeatId());
        if (reserveRequest.getEventId() == null || reserveRequest.getSeatId() == null) {
            logger.error("POST /partner/reserve: Invalid event or seat, or already booked.");
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("errorCode", 90001);
            error.put("message", "Invalid event or seat, or already booked.");
            return ResponseEntity.badRequest().body("Invalid event or seat, or already booked.");
        }
        try {
            ReserveResponse reserveResponse = partnerService.reserve(reserveRequest.getEventId(), reserveRequest.getSeatId());
            logger.info("SUCCESSFUL POST /partner/reserve: Reservation, reservation_id: {}", reserveResponse.getReservationId());
            return ResponseEntity.ok(reserveResponse);
        } catch (IllegalArgumentException e) {
            logger.error("POST /partner/reserve: Failed to reserve seat, because of INTERNAL SERVER ERROR: {}", e.getMessage());
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("errorCode", e.getMessage().contains("esemény") ? 90001 : e.getMessage().contains("szék") ? 90002 : 90010);
            error.put("message", "Failed to reserve seat");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        } catch (Exception e) {
            logger.error("POST /partner/reserve: Failed to reserve seat, because of INTERNAL SERVER ERROR: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
