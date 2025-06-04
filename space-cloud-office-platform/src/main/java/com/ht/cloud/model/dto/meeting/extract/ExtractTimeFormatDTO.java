package com.ht.cloud.model.dto.meeting.extract;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExtractTimeFormatDTO {

    private int timeIdx = -1;

    public String initTimeIex(String time) {
        String[] timeDatas = time.split(":");
        int min = Integer.parseInt(timeDatas[0]), hour = 0, sec = Integer.parseInt(timeDatas[1]);
        if (min > 59) {
            hour = min / 60;
            min = min % 60;
        }
        String timeIdxInfo = String.format("%02d:%02d:%02d", hour, min, sec);
        timeIdx = Integer.parseInt(timeIdxInfo.replaceAll(":", "").replaceAll("\\.", ""));
        return timeIdxInfo;
    }

}
