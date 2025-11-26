package com.ht.cloud.model.vo.orbit;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class MeanOrbitElementVO {

    /**
     * 卫星ID
     */
    private String sat;

    private  Object key1;

    private  Object key2;

    public MeanOrbitElementVO(String sat, Object key1) {
        this.sat = sat;
        this.key1 = key1;
    }

    public MeanOrbitElementVO(String sat, Object key1, Object key2) {
        this.sat = sat;
        this.key1 = key1;
        this.key2 = key2;
    }
}
