package com.ht.cloud.config.function;

import com.ht.cloud.config.function.base.BaseFunction;
import com.ht.cloud.model.bo.ParamVerifyInfo;
import com.ht.cloud.model.enums.ParamJudgeTypeEnum;
import com.ht.cloud.utils.ValidateUtil;

public class InFunction extends BaseFunction {

    @Override
    protected boolean verify(ParamVerifyInfo verifyDTO) {
        return ValidateUtil.in(verifyDTO.getParamData().getParamValue(),
                verifyDTO.getValueList().stream().map(item -> Double.valueOf(item.toString())).toArray(Double[]::new));
    }

    @Override
    protected ParamJudgeTypeEnum judgeType() {
        return ParamJudgeTypeEnum.IN;
    }
}