package com.example.partner.dto.events;

import lombok.Data;

@Data
public class Events {

    private Long eventId;
    private String title;
    private String location;
    private String startTimeStamp;
    private String endTimeStamp;
}
