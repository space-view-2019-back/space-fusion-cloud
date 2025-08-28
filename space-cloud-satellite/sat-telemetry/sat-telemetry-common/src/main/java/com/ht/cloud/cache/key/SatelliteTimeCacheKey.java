package com.ht.cloud.cache.key;

import com.ht.cloud.model.enums.DelayFlagEnum;

import java.util.Objects;

/**
 * @program: sat-manager-cloud
 * @description: 星时缓存组合key
 * @author: JiachengLai
 * @create: 2023-10-22
 **/
public record SatelliteTimeCacheKey(Long satelliteId, Long taskId, DelayFlagEnum delayFlag) {
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SatelliteTimeCacheKey other = (SatelliteTimeCacheKey) o;
        return Objects.equals(satelliteId, other.satelliteId) &&
                Objects.equals(taskId, other.taskId) &&
                delayFlag == other.delayFlag;
    }

    @Override
    public int hashCode() {
        return Objects.hash(satelliteId, taskId, delayFlag);
    }
}