package com.wfms.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.wfms.enums.HolidayType;
import com.wfms.util.JacksonUtil;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@Data
public class CalcTimeDto {

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime dateTime;
    private Integer calcHour;
    private List<HolidayType> holidayCfg;
    private boolean plus;


    public static void main(String[] args) {
        CalcTimeDto calcTimeDto = new CalcTimeDto();
        calcTimeDto.setDateTime(LocalDateTime.now());
        calcTimeDto.setCalcHour(3);
        calcTimeDto.setHolidayCfg(Arrays.asList(HolidayType.HOLIDAY));
        System.out.println(JacksonUtil.toJsonString(calcTimeDto));
    }
}


