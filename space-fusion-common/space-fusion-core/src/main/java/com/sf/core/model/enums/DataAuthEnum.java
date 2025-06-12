package com.sf.core.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.sf.core.model.bo.user.LoginUserInfo;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Getter
@AllArgsConstructor
public enum DataAuthEnum {

    /**
     * 指标模板 (101)
     */
    INDICATORS_TEMPLATES(101),

    /**
     * 指标考核计划 (102)
     */
    INDICATORS_EXAMINE_PLAN(102),

    ;

    /**
     * 类型的唯一标识符。
     */
    @JsonValue
    @EnumValue
    private Integer type;


    @JsonCreator
    public static DataAuthEnum getEnum(Integer type) {
        DataAuthEnum[] enums = DataAuthEnum.values();
        for (DataAuthEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

    public String getAuthSql(LoginUserInfo userInfo) {
        if(!userInfo.isCommonUser()){
            return StrUtil.EMPTY;
        }
        return String.format(" union all select ref_id from r_data_auth where data_type = %s and user_id = %s ",getType(),userInfo.getUserId());
    }


}
