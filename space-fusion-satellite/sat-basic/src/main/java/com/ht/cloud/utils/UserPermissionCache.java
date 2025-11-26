package com.ht.cloud.utils;

import org.roaringbitmap.longlong.Roaring64NavigableMap;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class UserPermissionCache {

    // Key: 用户ID, Value: 该用户拥有的所有权限ID的位图
    // 这里假设你的权限 ID 是 Long 类型的
    private final Map<Long, Roaring64NavigableMap> paramCache = new ConcurrentHashMap<>();

//    private final Map<Long, Roaring64NavigableMap> instructionCache = new ConcurrentHashMap<>();

    /**
     * 刷新某个用户的缓存
     * (当 Redis 广播收到消息，或初始化时调用)
     */
    public void refreshUserParam(Long userId, List<Long> dbPermissionIds) {
        Roaring64NavigableMap bitmap = new Roaring64NavigableMap();
        for (Long pid : dbPermissionIds) {
            bitmap.addLong(pid);
        }
        paramCache.put(userId, bitmap);
    }

    /**
     * 核心校验方法
     */
    public boolean hasParamPermission(Long userId, Long resourceId) {
        Roaring64NavigableMap userPerms = paramCache.get(userId);
        if (userPerms == null) {
            return false;
        }
        return userPerms.contains(resourceId);
    }

//    /**
//     * 刷新某个用户的缓存
//     * (当 Redis 广播收到消息，或初始化时调用)
//     */
//    public void refreshUserInstruction(Long userId, List<Long> dbPermissionIds) {
//        Roaring64NavigableMap bitmap = new Roaring64NavigableMap();
//        for (Long pid : dbPermissionIds) {
//            bitmap.addLong(pid);
//        }
//        paramCache.put(userId, bitmap);
//    }
//
//    /**
//     * 核心校验方法
//     */
//    public boolean hasInstructionPermission(Long userId, Long resourceId) {
//        Roaring64NavigableMap userPerms = paramCache.get(userId);
//        if (userPerms == null) {
//            return false;
//        }
//        return userPerms.contains(resourceId);
//    }
}
