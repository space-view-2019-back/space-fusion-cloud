package com.ht.cloud.vo;

import com.ht.cloud.model.enums.QualityTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class FrameQualityTagVo {

    /**
     * 下标
     */
    private Integer idx;

    /**
     * 类型
     */
    private List<QualityTypeEnum> types;
}
