package com.ht.cloud.model.bo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class StationInfo implements Serializable {

    /**
     *
     */
    private static final long serialVersionUID = 1L;

    private String bitMark;

    private boolean alreadyPushMsg = false;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime endTime;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime startTime;

    public StationInfo(String bitMark, LocalDateTime startTime) {
        super();
        this.bitMark = bitMark;
        this.startTime = startTime;
    }
}
