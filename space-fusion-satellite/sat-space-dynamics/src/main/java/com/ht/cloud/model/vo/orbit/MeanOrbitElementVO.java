package com.ht.cloud.model.vo.orbit;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "平根轨道元素视图对象")
@Data
@NoArgsConstructor
public class MeanOrbitElementVO {

    @Schema(description = "卫星名称")
    /**
     * 卫星ID
     */
    private String sat;

    @Schema(description = "第一个参数值")
    private  Object key1;

    @Schema(description = "第二个参数值")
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
