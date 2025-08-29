package com.sf.core.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum FileTransEnums {

    /**
     * 转PDF
     */
    WORD_PDF("WORD_PDF"),

    /**
     * 先转PDF后转png
     */
    WORD_PDF_PNG("WORD_PDF_PNG"),

    /**
     * 视频转MP4 H264
     */
    VIDEO_MP4_H_364("VIDEO_MP4_H_364"),
    ;

    @EnumValue
    @JsonValue
    private final String type;   // 模板类型


    @JsonCreator
    public static FileTransEnums getEnum(String type) {
        FileTransEnums[] enums = FileTransEnums.values();
        for (FileTransEnums temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
