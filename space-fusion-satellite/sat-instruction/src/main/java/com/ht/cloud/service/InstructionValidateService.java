package com.ht.cloud.service;

import com.ht.cloud.model.entity.BInstructionRule;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.BParamData;

/**
 * @author WangHuan
 * @date 2021年4月27日
 */
public interface InstructionValidateService {

    boolean validateParamInfo(Long telemetryPlanId, BParamData paramData, BParam param, BInstructionRule instructionRule);

    BParamData getParamData(Long telemetryPlanId, Long paramId);

    BParamData getParamData(Long telemetryPlanId, BParam param);

    BParam getParamByCache(Long paramId);

}
