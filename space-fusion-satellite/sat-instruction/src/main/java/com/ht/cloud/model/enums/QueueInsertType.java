package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum QueueInsertType {

    FIRST_NODE(1, "节点头部插入"),
    LAST_NODE(2, "节点尾部插入");

    @JsonValue
    @EnumValue
    private Integer insertType;

    private String desc;

    @JsonCreator
    public static QueueInsertType getEnum(Integer insertType) {
        QueueInsertType[] enums = QueueInsertType.values();
        for (QueueInsertType temp : enums) {
            if (temp.getInsertType().equals(insertType)) {
                return temp;
            }
        }
        return null;
    }
}
