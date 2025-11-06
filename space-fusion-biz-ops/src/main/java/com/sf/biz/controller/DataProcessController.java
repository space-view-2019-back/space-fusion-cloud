package com.sf.biz.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;

import com.sf.biz.model.bo.CallbackData;
import com.sf.biz.model.bo.DiffJsonData;
import com.sf.biz.model.entity.BDataVersion;
import com.sf.biz.model.entity.RDataProcess;
import com.sf.biz.model.enums.DataVersionHandleEnum;
import com.sf.biz.model.enums.OperationTypeEnum;
import com.sf.biz.service.IBDataVersionService;
import com.sf.biz.service.IRDataProcessService;
import com.sf.biz.util.ServiceUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.process.ProcessCallbackBO;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.enums.SfProcessStatusEnum;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 流程处理接口
 */
@Slf4j
@RestController
@RequestMapping("/data-process")
@SatPermission(apiDesc = "/流程处理接口")
public class DataProcessController {


    @Autowired
    private IBDataVersionService dataVersionService;

    @Autowired
    private IRDataProcessService dataProcessService;

    /**
     * 流程处理回调(成功)
     *
     * @return
     */
    @SatPermission(apiDesc = "流程处理回调(成功)", type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/successCallBack")
    public CommonResponse<?> successCallBack(@RequestBody @Valid ProcessCallbackBO callbackBO) {
        log.info("流程处理回调(成功) {}", callbackBO.getRefId());
        RDataProcess dataProcess =  dataProcessService.getById(callbackBO.getRefId());
        if(ObjectUtil.isNull(dataProcess)){
            log.info("流程处理回调(成功) 异常！！！！！{}",  callbackBO.getRefId());
            return CommonResponse.errorID();
        }
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            dataProcessService.lambdaUpdate()
                    .eq(RDataProcess::getId, callbackBO.getRefId())
                    .set(RDataProcess::getProcessStatus, SfProcessStatusEnum.COMPLETED)
                    .set(RDataProcess::isProcessLock, Boolean.FALSE)
                    .set(RDataProcess::getUpdatedAt, LocalDateTime.now())
                    .set(RDataProcess::getUpdatedBy, ServiceUtil.SYSTEM_ID)
                    .update();
        });
        return CommonResponse.success();
    }


    /**
     * 流程处理回调(失败)
     *
     * @return
     */
    @SatPermission(apiDesc = "流程处理回调(失败)", type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/failCallBack")
    public CommonResponse<?> failCallBack(@RequestBody @Valid ProcessCallbackBO callbackBO) {
        return cancelCallBack(callbackBO, SfProcessStatusEnum.REJECTED);
    }

    /**
     * 流程处理回调(取消)
     *
     * @return
     */
    @SatPermission(apiDesc = "流程处理回调(取消)", type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/cancelCallBack")
    public CommonResponse<?> cancelCallBack(@RequestBody @Valid ProcessCallbackBO callbackBO) {
        return cancelCallBack(callbackBO, SfProcessStatusEnum.REVOKED);
    }

    public CommonResponse<?> cancelCallBack(ProcessCallbackBO callbackBO, SfProcessStatusEnum processStatus) {
        log.info("流程处理回调({}) {}", callbackBO.getRefId(), processStatus.getDesc());
       RDataProcess dataProcess =  dataProcessService.getById(callbackBO.getRefId());
       if(ObjectUtil.isNull(dataProcess)){
           log.info("流程处理回调({}}) 异常！！！！！{}", processStatus.getDesc(), callbackBO.getRefId());
           return CommonResponse.errorID();
       }
        dataProcessService.lambdaUpdate()
                .eq(RDataProcess::getId, callbackBO.getRefId())
                .set(RDataProcess::getProcessStatus, processStatus)
                .set(RDataProcess::isProcessLock, Boolean.FALSE)
                .set(RDataProcess::getUpdatedAt, LocalDateTime.now())
                .set(RDataProcess::getUpdatedBy, ServiceUtil.SYSTEM_ID)
                .update();
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            CallbackData callbackData = JacksonUtil.parseObject(callbackBO.getCallbackData(), CallbackData.class);
            Map<Long, DiffJsonData> diffJsonDataMap = callbackData.getDiffJsonDataMap();

            resetData(callbackData.getProcessTypeEnum().getTableName(),dataProcess.getDataId(),dataProcess.getProcessId(), diffJsonDataMap.get(dataProcess.getDataId()));
            diffJsonDataMap.remove(callbackBO.getRefId());
            if(CollectionUtil.isNotEmpty(diffJsonDataMap) && StrUtil.isNotBlank(callbackData.getProcessTypeEnum().getSubTableName())){
                diffJsonDataMap.forEach((dataId,item)->{
                    resetData(callbackData.getProcessTypeEnum().getSubTableName(),dataId,dataProcess.getRequestId(),item);
                });
            }
        });
        return CommonResponse.success();
    }

    private void resetData(String tableName,Long dataId,Long requestId , DiffJsonData diffJsonData) {
        switch (diffJsonData.getOperationType()){
            case CREATE -> {
                dataVersionService.removeData(tableName,dataId);
                dataVersionService.lambdaUpdate().eq(BDataVersion::getDataId, dataId).remove();
            }
            case UPDATE,DELETE -> {
                //找到当前数据的最后一个版本，将数据拿出来进行回退
                BDataVersion dataVersion =  dataVersionService.getLast(dataId);
                dataVersion.setHandleType(DataVersionHandleEnum.APPLY_ROLLBACK);
                dataVersion.setRequestId(requestId);
                dataVersion.setCreatedBy(ServiceUtil.SYSTEM_ID);
                dataVersion.setId(IdUtil.getSnowflakeNextId());

                String changeData = dataVersion.getVersionData();
                dataVersion.setChangeData(StrUtil.EMPTY_JSON);
                dataVersionService.save(dataVersion);
                Map<String, String> changeDataMap = new HashMap<>();
                if(OperationTypeEnum.DELETE.equals(diffJsonData.getOperationType())){
                    changeDataMap.put("delFlag",String.valueOf(DeleteFlagEnum.NORMAL.getCode()));
                }else{
                    changeDataMap =JacksonUtil.jsonToMap(changeData, String.class, String.class);
                }
                dataVersionService.rollbackData(dataVersion.getId(), tableName,dataId,changeDataMap);
            }

            case NORMAL -> {}
        }

    }
}
