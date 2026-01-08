package com.ht.cloud.model.vo.report;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.model.enums.ConditionEnum;
import com.sf.core.exception.InvalidParamException;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConditionalParamVO {
    /**
     * 参数id
     */
    private Long paramId;

    /**
     * 参数条件
     */
    private ConditionEnum condition;

    /**
     * 最小值
     */
    private Double minValue;

    /**
     * 最大值
     */
    private Double maxValue;

    /**
     * 状态值Set
     */
    private Set<Double> statusSet;

    /**
     * 判断参数是否符合条件
     */
    public Boolean checkCondition(Double paramValue) {
        if (this.condition == null) {
            return true;
        }
        switch (this.condition) {
            case RANGE: {
                // 存在剔野最小值且当前值小于剔野值
                if (this.minValue != null && paramValue < this.minValue) {
                    return false;
                }
                // 存在剔野最大值且当前值大于最大值
                if (this.maxValue != null && paramValue > this.maxValue) {
                    return false;
                }
                return true;
            }
            case STATUS: {
                if (CollectionUtil.isEmpty(this.statusSet)) {
                    return false;
                }
                return this.statusSet.contains(paramValue);
            }
            default:
               throw new InvalidParamException("参数筛选条件不存在！");
        }
    }
}