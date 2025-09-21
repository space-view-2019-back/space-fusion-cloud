package com.ht.cloud.cache.key;

/**
 * @program: sat-manager-cloud
 * @description: 包含两个字段的复合键
 * @author: JiachengLai
 * @create: 2023-10-20
 **/
public record DoubleCompositeCacheKey(Object key1, Object key2) {
}
