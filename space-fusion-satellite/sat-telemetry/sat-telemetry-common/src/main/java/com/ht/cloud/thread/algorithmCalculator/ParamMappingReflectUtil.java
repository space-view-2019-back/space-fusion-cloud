package com.ht.cloud.thread.algorithmCalculator;

import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.BParamData;
import com.sf.core.utils.JacksonUtil;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 参数映射反射工具类
 * 根据 paramMapping 约定格式，动态解析遥测参数编码并通过反射填充任意参数对象字段，
 * 兼容不同的参数类（只需字段名与 mapping 中 fieldName 一致即可）。
 */
public class ParamMappingReflectUtil {

    /**
     * 解析 paramMapping JSON 字符串为映射列表
     */
    public static List<ParamMappingItem> parseMapping(String paramMappingJson) {
        return JacksonUtil.jsonToList(paramMappingJson, ParamMappingItem.class);
    }

    /**
     * 根据映射列表和卫星ID，从缓存中查找参数实体并提取 ID 数组，用于后续数据查询
     */
    public static Long[] resolveParamIds(List<ParamMappingItem> mappings, Long satelliteId) {
        return mappings.stream()
                .map(item -> CacheManager.getBParam(satelliteId, item.getCode()))
                .map(BParam::getId)
                .toArray(Long[]::new);
    }

    /**
     * 通过反射将 paramDataList 按 mappings 填充到目标对象的字段上。
     * <p>
     * 规则：
     * <ul>
     *   <li>mapping 中每个 code 对应的 {@link BParamData} 必须全部存在，否则返回 {@code false}，对象不加入结果集</li>
     *   <li>type=BigDecimal 时转换为 {@link BigDecimal}，其余类型直接以 String 写入</li>
     *   <li>目标类中不存在的字段会跳过（不影响其他字段）</li>
     * </ul>
     *
     * @param target        要填充的目标对象
     * @param paramDataList 同一时刻的遥测数据列表
     * @param mappings      参数映射配置
     * @param <T>           目标对象类型，兼容不同参数类
     * @return true=全部必填字段填充成功；false=存在缺失字段
     */
    public static <T> boolean fillParamObject(T target, List<BParamData> paramDataList,
                                              List<ParamMappingItem> mappings) {
        Map<String, BParamData> codeDataMap = paramDataList.stream()
                .collect(Collectors.toMap(BParamData::getParaCode, Function.identity(), (a, b) -> a));

        for (ParamMappingItem mapping : mappings) {
            BParamData paramData = codeDataMap.get(mapping.getCode());
            if (paramData == null) {
                return false;
            }
            Field field = findField(target.getClass(), mapping.getFieldName());
            if (field == null) {
                continue;
            }
            try {
                field.setAccessible(true);
                field.set(target, convertValue(paramData.getParamValueDetail(), mapping.getType()));
            } catch (IllegalAccessException e) {
                throw new RuntimeException("反射设置字段失败: " + mapping.getFieldName(), e);
            }
        }
        return true;
    }

    /**
     * 向上遍历类继承链查找字段（支持子类/父类字段）
     */
    private static Field findField(Class<?> clazz, String fieldName) {
        Class<?> current = clazz;
        while (current != null && current != Object.class) {
            try {
                return current.getDeclaredField(fieldName);
            } catch (NoSuchFieldException e) {
                current = current.getSuperclass();
            }
        }
        return null;
    }

    /**
     * 按 type 声明将字符串值转换为对应的 Java 类型
     */
    private static Object convertValue(String value, String type) {
        if ("BigDecimal".equals(type)) {
            return new BigDecimal(value);
        }
        return value;
    }
}
