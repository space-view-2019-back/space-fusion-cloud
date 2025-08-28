package com.ht.cloud.model.vo.ship;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AisTrackVo {

    /**
     * 经度
     */
    private Float lat;

    /**
     * 纬度
     */
    private Float lon;

    /**
     * 时间戳
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime timestamp;

    /**
     * 航迹向
     */
    private Float td;

    /**
     * 航速
     */
    private Float ss;

}
