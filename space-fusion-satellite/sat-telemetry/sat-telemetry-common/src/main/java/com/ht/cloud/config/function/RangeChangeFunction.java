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
        boolean isAdd = Boolean.parseBoolean(verifyDTO.getValueList().get(0).toString());
        Double diffRang = Double.valueOf(verifyDTO.getValueList().get(1).toString());
        return ValidateUtil.rangeChange(historyData.getParamValue(), verifyDTO.getParamData().getParamValue(),
                diffRang, verifyDTO.getParam().getMaxValue(),isAdd);
    }

    @Override
    protected ParamJudgeTypeEnum judgeType() {
        return ParamJudgeTypeEnum.RANGE_CHANGE;
    }

    public static void main(String[] args) {
        System.out.println(ValidateUtil.rangeChange(14, 15, 4, 255,Boolean.FALSE));
        System.out.println(ValidateUtil.rangeChange(14, 20, 4, 255,Boolean.FALSE));
        System.out.println(ValidateUtil.rangeChange(253, 2, 4, 255,Boolean.FALSE));
        System.out.println(ValidateUtil.rangeChange(253, 12, 4, 255,Boolean.FALSE));
        System.out.println(ValidateUtil.rangeChange(15, 12, 4, 255,Boolean.FALSE));
        System.out.println("========================");
        System.out.println(ValidateUtil.rangeChange(15, 10, 4, 255,Boolean.TRUE));
        System.out.println(ValidateUtil.rangeChange(15, 12, 4, 255,Boolean.TRUE));
        System.out.println(ValidateUtil.rangeChange(2, 255, 4, 255,Boolean.TRUE));
        System.out.println(ValidateUtil.rangeChange(2, 251, 4, 255,Boolean.TRUE));
        System.out.println(ValidateUtil.rangeChange(2, 6, 4, 255,Boolean.TRUE));

    }
}