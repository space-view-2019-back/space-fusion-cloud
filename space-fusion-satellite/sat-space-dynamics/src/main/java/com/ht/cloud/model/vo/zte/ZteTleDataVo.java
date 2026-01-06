package com.ht.cloud.model.vo.zte;


import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZteTleDataVo {

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.UTC_PATTERN, timezone = "GMT+8")
    private LocalDateTime epoch;

    private List<String> tle;

    public static ZteTleDataVo ety(LocalDateTime epoch,String satId, String line1, String line2) {
        return  new ZteTleDataVo(epoch.minusHours(8),List.of(satId,line1,line2));
    }

}
