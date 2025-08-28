package com.ht.cloud.utils;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.enums.ProcIdTypeEnum;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-03-25
 */
@Slf4j
@Order(2)
public class CacheService extends CacheUtil {


    /**
     * 定义一个缓存对象，用于存储人机token
     * 使用 Caffeine 构建缓存，设置过期时间为10分钟。
     */
    public static Cache<String, String> authTokenCache = Caffeine.newBuilder().expireAfterWrite(Duration.ofMinutes(10)).build();

    /* ++++++++++++++++++++++++++++++++++BSatellite相关缓存++++++++++++++++++++++++++++++++++ */
    /**
     * 参数对象缓存
     */
    private static Map<String, BParam> paramCache = new HashMap<>();

    public static void putParamCache(BParam param) {
        paramCache.put(param.getId().toString(), param);
        paramCache.put(param.getParaCode() + "_" + param.getSatelliteId(), param);

        if (ProcIdTypeEnum.DESCRIPTION.equals(param.getProcId()) && StrUtil.isNotEmpty(param.getProcDesc())) {
            ServiceUtil.instance.getParamDescMap().put(param.getId(), paramInfoMap(param, param.getProcDesc()));
        }
    }

    public static BParam getParamCache(String paramKey) {
        return paramCache.get(paramKey);
    }

    public static BParam getParamCache(Long paramId) {
        return paramCache.get(paramId.toString());
    }

    private static Map<Integer, String> paramInfoMap(BParam param, String proDesc) {
        Map<Integer, String> retMap = new HashMap<>();
        StrUtil.split(proDesc.replaceAll(StrUtil.SPACE, StrUtil.EMPTY), "|").forEach(item -> {
            String[] itemInfo = item.split("-");
            if (itemInfo.length == 2) {
                try {
                    retMap.put(Integer.valueOf(itemInfo[0]), itemInfo[1]);
                } catch (Exception e) {
                    log.error("{}#{} 错误描述值{}", param.getParaCode(), param.getSatelliteId(), item);
                }
            }
        });
        return retMap;
    }

}
