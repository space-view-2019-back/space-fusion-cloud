package com.sf.biz.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.sf.biz.model.bo.CallbackData;
import com.sf.biz.model.bo.DiffJsonData;
import com.sf.biz.model.entity.RDataProcess;
import com.sf.biz.dao.mapper.RDataProcessMapper;
import com.sf.biz.model.enums.DataProcessTypeEnum;
import com.sf.biz.model.enums.OperationTypeEnum;
import com.sf.biz.service.IRDataProcessService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.service.feign.SpaceFusionOfficePlatformFeignService;
import com.sf.biz.util.ServiceUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.process.SubmitProcessBO;
import com.sf.core.model.bo.user.LoginUserInfo;
import com.sf.core.model.vo.process.SfProcessNodeVo;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-10-20
 */
@Slf4j
@Service
public class RDataProcessServiceImpl extends ServiceImpl<RDataProcessMapper, RDataProcess> implements IRDataProcessService {


    @Autowired
    private SpaceFusionOfficePlatformFeignService spaceFusionOfficePlatformFeignService;


    @Override
    public void generateCallBack(DataProcessTypeEnum processTypeEnum, OperationTypeEnum operationType,
                                 LoginUserInfo loginUserInfo, Long dataId, Long reqId, Object cacheObj,
                             Map<Long, DiffJsonData> diffJsonDataMap, Map<String, String> cardInfoMap, List<SfProcessNodeVo> nodeVos) {

        RDataProcess dataProcess = new RDataProcess(reqId, dataId);
        dataProcess.setCreatedBy(loginUserInfo.getUserId());

        SubmitProcessBO submitProcessBO = new SubmitProcessBO(ServiceUtil.TEMPLATE_GROUP_TYPE, ServiceUtil.getTemplateType(processTypeEnum), nodeVos);
        cardInfoMap.put("process_type", String.format("%s (%s) ",processTypeEnum.getDesc(),operationType.getDesc()));
        cardInfoMap.put("assign_user", loginUserInfo.getUsername());
        cardInfoMap.put("assign_department", loginUserInfo.getDepartment());


        submitProcessBO.setCallbackData(CallbackData.makeData(processTypeEnum,operationType,diffJsonDataMap));

        submitProcessBO.setDataId(dataProcess.getId());
        submitProcessBO.setCacheData(JacksonUtil.toJsonString(cacheObj));
        submitProcessBO.setCardInfoMap(cardInfoMap);
        submitProcessBO.setLoginId(loginUserInfo.getUserId());
        submitProcessBO.setSuccessCallbackUrl("space-fusion-biz-ops/data-process/successCallBack");
        submitProcessBO.setFailCallbackUrl("space-fusion-biz-ops/data-process/failCallBack");
        submitProcessBO.setCancelCallbackUrl("space-fusion-biz-ops/data-process/cancelCallBack");

        save(dataProcess);
        try {
            //后面要记录每次请求结果
            CommonResponse<Long> response = spaceFusionOfficePlatformFeignService.processSubmit(submitProcessBO);
            log.info("远程发起OA调用，返回结果 {}", JacksonUtil.toJsonString(response));
            if (!response.isStatus()) {
                throw new InvalidParamException("OA调用失败！！！");
            }
            lambdaUpdate()
                    .eq(RDataProcess::getId, dataProcess.getId())
                    .set(RDataProcess::getProcessId, response.getInfo())
                    .update();
        } catch (Exception e) {
            removeById(dataProcess.getId());
            throw new InvalidParamException("发起OA审批失败！！！");
        }
    }

    @Override
    public void validProcess(Long requestId) {
        RDataProcess dataProcess = lambdaQuery().eq(RDataProcess::getRequestId, requestId).one();
        if (Objects.isNull(dataProcess)) {
            throw new InvalidParamException("ID异常");
        }
        if (dataProcess.isProcessLock()) {
            throw new InvalidParamException("流程未结束，禁止操作..");
        }
    }
}
