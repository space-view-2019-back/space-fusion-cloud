package com.ht.cloud.model.bo;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class SensorData extends BaseData {

    protected String sensor_second;
    protected Integer sensor_ms;
    protected BigDecimal sensor_q4;
    protected BigDecimal sensor_q1;
    protected BigDecimal sensor_q2;
    protected BigDecimal sensor_q3;
    protected String sensor_effect;

    @Override
    public BigDecimal getImageTime() {
        return BigDecimal.valueOf(Long.valueOf(sensor_second)).add(BigDecimal.valueOf(sensor_ms * 0.001));
    }
}
