package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.ht.cloud.model.entity.BMeeting;
import com.ht.cloud.model.entity.BOfficialRelease;
import com.ht.cloud.model.entity.BOfficialReview;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum LevelDictTypeEnum {

    /*
     * 0 - 题库
     */
    QUESTION_BANK(0)

    /*
     * 1 - 考试
     */
    ,EXAM(1)

    /*
     * 2 - 绩效分类
     */
    ,PREF_TYPE(2)

    /*
     * 3 - 课程分类
     */
    ,COURSE_TYPE(3)

    /*
     * 4 - 培训分类
     */
    ,TRAINING_TYPE(4)
    ;




    @EnumValue
    @JsonValue
    private final Integer type;   // 模板类型


    @JsonCreator
    public static LevelDictTypeEnum getEnum(Integer type) {
        LevelDictTypeEnum[] enums = LevelDictTypeEnum.values();
        for (LevelDictTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
