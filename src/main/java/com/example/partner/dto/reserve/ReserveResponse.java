package com.example.partner.dto.reserve;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ReserveResponse {
    private boolean success;
    private Long reservationId;

}
