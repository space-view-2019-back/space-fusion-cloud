package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@AllArgsConstructor
public enum SaveDataSource {
    NONE(1, "不入库"),
    TD_ENGINE(2, "TD数据库"),
    POSTGRE_SQL(3, "PG数据库");

    @Setter
    @EnumValue
    private Integer type;

    @Getter
    @Setter
    private String desc;

    @JsonCreator
    public static SaveDataSource getEnumByType(Integer type) {
        SaveDataSource[] enums = SaveDataSource.values();
        for (SaveDataSource temp : enums) {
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