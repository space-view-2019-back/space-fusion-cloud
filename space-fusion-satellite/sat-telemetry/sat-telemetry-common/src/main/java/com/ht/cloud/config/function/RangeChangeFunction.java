package com.ht.cloud.config.function;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.config.function.base.BaseFunction;
import com.ht.cloud.model.bo.ParamVerifyInfo;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.model.enums.ParamJudgeTypeEnum;
import com.ht.cloud.utils.ValidateUtil;

public class RangeChangeFunction extends BaseFunction {

    @Override
    protected boolean verify(ParamVerifyInfo verifyDTO) {
        BParamData historyData = getHistoryParamData(verifyDTO);
        if (ObjectUtil.isEmpty(historyData)) {
            return true;
        }
        Boolean isAdd = Boolean.valueOf(verifyDTO.getValueList().get(0).toString());
        Double start = verifyDTO.getParamData().getParamValue(), end = Double.valueOf(verifyDTO.getValueList().get(1).toString());
        if (!isAdd) {
            end = verifyDTO.getParamData().getParamValue();
            start = Double.valueOf(verifyDTO.getValueList().get(1).toString());
        }
        return ValidateUtil.rangeChange(historyData.getParamValue(), verifyDTO.getParamData().getParamValue(),
                start, end, verifyDTO.getParam().getMaxValue());
    }

    @Override
    protected ParamJudgeTypeEnum judgeType() {
        return ParamJudgeTypeEnum.RANGE_CHANGE;
    }
}