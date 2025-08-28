package com.ht.cloud.config.function;

import com.ht.cloud.config.function.base.BaseFunction;
import com.ht.cloud.model.bo.ParamVerifyInfo;
import com.ht.cloud.model.enums.ParamJudgeTypeEnum;
import com.ht.cloud.utils.ValidateUtil;

public class GtFunction extends BaseFunction {

    @Override
    protected boolean verify(ParamVerifyInfo verifyDTO) {
        return ValidateUtil.gt(verifyDTO.getParamData().getParamValue(), Double.valueOf(verifyDTO.getValueList().get(0).toString()));
    }

    @Override
    protected ParamJudgeTypeEnum judgeType() {
        return ParamJudgeTypeEnum.GT;
    }

}