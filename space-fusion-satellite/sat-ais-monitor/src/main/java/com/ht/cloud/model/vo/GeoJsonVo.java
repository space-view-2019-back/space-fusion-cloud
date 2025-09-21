package com.ht.cloud.model.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class GeoJsonVo {

    private String type;

    private Object coordinates;

    private Integer longLatCount = 0;

    private BigDecimal longSum;

    private BigDecimal latSum;

}
