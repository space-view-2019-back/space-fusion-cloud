package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2023-07-05
 **/

@Getter
@AllArgsConstructor
public enum AnalyzeTypeEnum {
    VALUE(1),// 值统计，最大/最小/平均值
    CHANGE(2),// 变化统计，累计变化数量
    PROPORTION(3);// 占比统计，数据占比

    @Setter
    @EnumValue
    private Integer type;

    @JsonCreator
    public static com.ht.cloud.model.enums.AnalyzeTypeEnum getEnumByType(Integer type) {
        com.ht.cloud.model.enums.AnalyzeTypeEnum[] enums = values();
        for (com.ht.cloud.model.enums.AnalyzeTypeEnum temp : enums) {
            if (temp.type.equals(type)) {
                return temp;
            }
        }
        return null;
    }

    @JsonValue
    public Integer getType() {
        return type;
    }
}
