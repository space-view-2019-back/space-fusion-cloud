package com.ht.cloud.cache.key;

import com.ht.cloud.model.enums.DelayFlagEnum;

import java.util.Objects;

/**
 * @program: sat-manager-cloud
 * @description: 参数历史值组合key
 * @author: JiachengLai
 * @create: 2023-10-22
 **/
public record ParamDataCacheKey(Long taskId, Long paramId, DelayFlagEnum delayFlag) {
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ParamDataCacheKey other = (ParamDataCacheKey) o;
        return Objects.equals(taskId, other.taskId) &&
                Objects.equals(paramId, other.paramId) &&
                delayFlag == other.delayFlag;
    }

    @Override
    public int hashCode() {
        return Objects.hash(taskId, paramId, delayFlag);
    }
}
