package com.ht.cloud.model.bo.algCalc;

import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.BParamData;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 参数映射反射工具类
 * 根据 paramMapping 约定格式，动态解析遥测参数编码并通过反射填充任意参数对象字段，
 * 兼容不同的参数类（只需字段名与 mapping 中 fieldName 一致即可）。
 */
@Slf4j
public class ParamMappingReflectUtil {

    /** 提取字符串开头的数字部分（含负号、小数点、科学计数法），用于去除单位后缀 */
    private static final Pattern NUMERIC_PREFIX =
            Pattern.compile("^[+-]?\\d+(\\.\\d+)?([eE][+-]?\\d+)?");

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
                .map(item -> {
                    BParam bParam = CacheManager.getBParam(satelliteId, item.getCode());
                    if(Objects.isNull(bParam)){
                        log.error("参数不存在 {}", item.getCode());
                    }
                    return bParam;
                })
                .map(BParam::getId)
                .toArray(Long[]::new);
    }

    /**
     * 通过反射将 paramDataList 按 mappings 尽可能填充到目标对象的字段上（partial fill）。
     * <p>
     * 规则：
     * <ul>
     *   <li>当前时刻数据中缺失的字段会跳过，对应目标字段保持默认值（null/0），不中断整体填充</li>
     *   <li>type=BigDecimal 时转换为 {@link BigDecimal}，其余类型直接以 String 写入</li>
     *   <li>目标类中不存在的字段（findField 返回 null）会跳过，不计入 filledCount</li>
     * </ul>
     * 调用方通过 {@link FillResult} 判断填充程度：
     * <ul>
     *   <li>{@link FillResult#isComplete()} — 所有字段均填充，等价于原来返回 {@code true}</li>
     *   <li>{@link FillResult#hasAny()} — 至少有一个字段被填充，可用于稀疏数据场景</li>
     *   <li>{@link FillResult#isEmpty()} — 完全无有效数据，整行可丢弃</li>
     * </ul>
     *
     * @param target        要填充的目标对象
     * @param paramDataList 同一时刻的遥测数据列表
     * @param mappings      参数映射配置
     * @param <T>           目标对象类型，兼容不同参数类
     * @return 填充结果，包含已填充数量与映射总数
     */
    public static <T> FillResult fillParamObject(T target, List<BParamData> paramDataList,
                                                 List<ParamMappingItem> mappings) {
        Map<String, BParamData> codeDataMap = paramDataList.stream()
                .collect(Collectors.toMap(BParamData::getParaCode, Function.identity(), (a, b) -> a));

        int filled = 0;
        for (ParamMappingItem mapping : mappings) {
            BParamData paramData = codeDataMap.get(mapping.getCode());
            if (paramData == null) {
                continue;
            }
            Field field = findField(target.getClass(), mapping.getFieldName());
            if (field == null) {
                continue;
            }
            try {
                field.setAccessible(true);
                field.set(target, convertValue(paramData.getParamValueDetail(), mapping.getType(), mapping.getStripUnit()));
                filled++;
            } catch (IllegalAccessException e) {
                throw new RuntimeException("反射设置字段失败: " + mapping.getFieldName(), e);
            } catch (NumberFormatException e){
                log.error("转换数字参数值失败: {}", mapping.getFieldName(), e);
                throw new RuntimeException("转换数字参数值失败: " + mapping.getFieldName(), e);
            }
        }
        return new FillResult(filled, mappings.size());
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
     * 按 type 声明将字符串值转换为对应的 Java 类型。
     * 当 stripUnit 不为 null 且为 true 时，先从原始值中提取前置数字部分再做类型转换。
     */
    private static Object convertValue(String value, String type, Boolean stripUnit) {
        if (value == null) {
            return null;
        }
        String numStr = value;
        if (stripUnit != null && stripUnit) {
            Matcher matcher = NUMERIC_PREFIX.matcher(value.trim());
            if (matcher.find()) {
                numStr = matcher.group();
            } else {
                throw new NumberFormatException("无法从带单位的值中提取数字: " + value);
            }
        }
        if ("BigDecimal".equals(type)) {
            return new BigDecimal(numStr);
        }
        return numStr;
    }
}
