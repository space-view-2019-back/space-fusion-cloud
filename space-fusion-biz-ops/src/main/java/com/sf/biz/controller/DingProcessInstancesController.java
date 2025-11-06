package com.sf.biz.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.aliyun.dingtalkworkflow_1_0.models.GetProcessInstanceResponseBody;
import com.sf.biz.constant.SfBizDictGlobalConstant;
import com.sf.biz.model.dto.ding.DingProcessDTO;
import com.sf.biz.model.dto.model.QueryModelSelectVO;
import com.sf.biz.model.entity.BDingProcessInstances;
import com.sf.biz.model.vo.contract.ContractPlanVO;
import com.sf.biz.model.vo.ding.DingProcessVO;
import com.sf.biz.service.IBDingProcessInstancesService;
import com.sf.biz.service.IDCustomDictService;
import com.sf.biz.service.feign.SpaceFusionProductionPlanningFeignService;
import com.sf.biz.util.DingDingUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * 钉钉流程接口
 */
@Slf4j
@RestController
@RequestMapping("/dingProcess")
@SatPermission(apiDesc = "钉钉流程接口")
@RequiredArgsConstructor
@Validated
public class DingProcessInstancesController {

    @Autowired
    private IBDingProcessInstancesService dingProcessInstancesService;

    @Autowired
    private IDCustomDictService customDictService;

    /**
     * 获取钉钉流程列表
     * @return
     */
    @SatPermission(apiDesc = "获取钉钉流程列表")
    @PostMapping("/list")
    public CommonResponse<DingProcessVO> list(@RequestBody @Valid DingProcessDTO dingProcessDTO) {
        Map<String,String> processCodeMap = JacksonUtil.jsonToMap(customDictService.getValue(SfBizDictGlobalConstant.DING_PROCESS_CRAWL_JOB), String.class,String.class);
        if(!processCodeMap.containsKey(dingProcessDTO.getProcessType())){
            return CommonResponse.error("processType");
        }

       String queryTitle =  SpaceFusionStpUtil.isCommonUser() ?  SpaceFusionStpUtil.getLoginInfo().getUsername()+ "提交的"+dingProcessDTO.getProcessType():"";

        List<String> titleList = new ArrayList<>();
        titleList.add("ID");
        titleList.add("标题");
        titleList.add("提交部门");
        titleList.add("提交时间");
        titleList.add("状态");
        DingProcessVO dingProcessVO = new DingProcessVO(titleList);
        List<BDingProcessInstances> dingProcessInstancesListL = dingProcessInstancesService.lambdaQuery()
                .eq(BDingProcessInstances::getProcessCode, processCodeMap.get(dingProcessDTO.getProcessType()))
//                .eq(BDingProcessInstances::getStatus, DingDingUtil.PROCESS_STATUS_COMPLETED)
                .eq(StrUtil.isNotBlank(queryTitle), BDingProcessInstances::getTitle, queryTitle)
                .ne(BDingProcessInstances::getResult, DingDingUtil.PROCESS_RESULT_REFUSE)
                .and(item ->
                        item.eq(BDingProcessInstances::getContractNodeId, dingProcessDTO.getContractNodeId()).or().isNull(BDingProcessInstances::getContractNodeId)
                ).orderByAsc(BDingProcessInstances::getContractNodeId)
                .orderByDesc(BDingProcessInstances::getCreateTime)
                .list();
        if(CollectionUtil.isNotEmpty(dingProcessInstancesListL)){
            AtomicInteger atomicInteger = new AtomicInteger(0);
            dingProcessInstancesListL.forEach((instances) -> {
                List<String> dataList = new ArrayList<>();
                dataList.add(instances.getId().toString());
                dataList.add(instances.getTitle());
                dataList.add(instances.getOriginatorDeptName());
                dataList.add(LocalDateTimeUtil.formatNormal(instances.getCreateTime()));
                List<GetProcessInstanceResponseBody.GetProcessInstanceResponseBodyResultFormComponentValues> valuesList = JacksonUtil.jsonToList(instances.getFormComponentValues(), GetProcessInstanceResponseBody.GetProcessInstanceResponseBodyResultFormComponentValues.class);
                valuesList.removeIf(item->"TableField".equals(item.getComponentType()));
                if(atomicInteger.incrementAndGet() == 1){
                    valuesList.forEach(item->{
                        titleList.add(item.getName());
                    });
                    titleList.add("绑定");
                }

                dataList.add(instances.processCompleted()?"已通过":"审批中");
                valuesList.forEach(item->{
                    String data = StrUtil.isBlank(item.getValue())?"无":item.getValue();
                    dataList.add(data);
                });
                dataList.add(dingProcessDTO.getContractNodeId().equals(instances.getContractNodeId())?"是":"否");

                dingProcessVO.getDataList().add(dataList);
            });
        }
        return CommonResponse.success(dingProcessVO);
    }

}
