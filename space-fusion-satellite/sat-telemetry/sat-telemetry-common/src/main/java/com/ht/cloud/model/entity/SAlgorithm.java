package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

import com.ht.cloud.model.enums.algorithmCalc.AlgorithmResultTypeEnum;
import com.ht.cloud.model.enums.algorithmCalc.AlgorithmTypeEnum;
import com.ht.cloud.model.enums.algorithmCalc.TriggerTimingTypeEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 算法配置表
 * </p>
 *
 * @author Wh
 * @since 2026-03-01
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("s_algorithm")
public class SAlgorithm implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 算法名称
     */
    private String algorithmName;

    /**
     * 算法类类型枚举值
     */
    private AlgorithmTypeEnum algorithmType;

    /**
     * 触发时机类型
     */
    private TriggerTimingTypeEnum triggerTimingType;

    /**
     * 处理描述
     */
    private String algorithmResultDesc;

    /**
     * 输出结果类型
     */
    private AlgorithmResultTypeEnum algorithmResultType;

    public static Map<String, String> parseParamMappingOptions(String algorithmResultDesc) {
        if (algorithmResultDesc == null || !algorithmResultDesc.contains("|")) {
            return null;
        }
        Map<String, String> result = new LinkedHashMap<>();
        String[] items = algorithmResultDesc.split("\\|");
        for (String item : items) {
            if (item == null || item.isEmpty()) {
                continue;
            }
            int dashIndex = item.indexOf('-');
            if (dashIndex > 0) {
                String key = item.substring(0, dashIndex);
                result.put(key, item);
            }
        }
        return result;
    }
}
