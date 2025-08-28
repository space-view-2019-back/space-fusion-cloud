package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@AllArgsConstructor
public enum FilePathTypeEnum {
    FTP(1, "FTP/SFTP"),
    OBS(2, "OBS"),
    LOCAL_ABSOLUTE(3, "本地绝对路径"),
    LOCAL_RELATIVE(4, "本地相对路径");

    @Setter
    @EnumValue
    private Integer type;

    @Getter
    @Setter
    private String desc;

    @JsonCreator
    public static FilePathTypeEnum getEnumByType(Integer type) {
        FilePathTypeEnum[] enums = FilePathTypeEnum.values();
        for (FilePathTypeEnum temp : enums) {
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
