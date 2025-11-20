package com.sf.quality.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.api.form.WaveDynamicFormMetadataApi;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.JacksonUtil;
import com.sf.form.model.dto.SimpleGetFormInfoListDTO;
import com.sf.form.model.vo.SimpleDynamicFormMetadataVO;
import com.sf.quality.model.dto.planExecution.QueryWaveProcessPlanExecutionNodeDataDTO;
import com.sf.quality.model.entity.BWaveProcessPlanExecutionNode;
import com.sf.quality.dao.mapper.BWaveProcessPlanExecutionNodeMapper;
import com.sf.quality.model.vo.WaveProcessPlanExecutionNodeDataPageVO;
import com.sf.quality.service.IBWaveProcessPlanExecutionNodeService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * <p>
 * 流程计划执行节点表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-11-04
 */
@Service
public class BWaveProcessPlanExecutionNodeServiceImpl extends ServiceImpl<BWaveProcessPlanExecutionNodeMapper, BWaveProcessPlanExecutionNode> implements IBWaveProcessPlanExecutionNodeService {

    @Autowired
    private WaveDynamicFormMetadataApi waveDynamicFormMetadataApi;
    @Override
    public CommonResponse<Page<WaveProcessPlanExecutionNodeDataPageVO>> selectPageData(QueryWaveProcessPlanExecutionNodeDataDTO dto) {
        Page<WaveProcessPlanExecutionNodeDataPageVO> dataPageVOPage = baseMapper.selectPageData(dto);
        List<WaveProcessPlanExecutionNodeDataPageVO> records = dataPageVOPage.getRecords();
        if(CollectionUtil.isEmpty(records)){
            return CommonResponse.success(dataPageVOPage);
        }
        List<Long> formIdList = records.stream().map(WaveProcessPlanExecutionNodeDataPageVO::getTargetFormId).toList();
        SimpleGetFormInfoListDTO simpleGetFormInfoListDTO = new SimpleGetFormInfoListDTO();
        simpleGetFormInfoListDTO.setIdList(formIdList);
        simpleGetFormInfoListDTO.setNeedAllData(false);
        CommonResponse<List<SimpleDynamicFormMetadataVO>> formInfoListResp = waveDynamicFormMetadataApi.getFormInfoList(simpleGetFormInfoListDTO);
        if(!formInfoListResp.isStatus()){
            return CommonResponse.error(formInfoListResp.getCode(), formInfoListResp.getMsg());
        }
        List<SimpleDynamicFormMetadataVO> formInfoList = formInfoListResp.getInfo();
        // formInfoList stream转成id vo map
        Map<Long, SimpleDynamicFormMetadataVO> dynamicFormMetadataVOMap = formInfoList.stream().collect(Collectors.toMap(SimpleDynamicFormMetadataVO::getId, SimpleDynamicFormMetadataVO -> SimpleDynamicFormMetadataVO));
        records.stream().forEach(record -> {
            SimpleDynamicFormMetadataVO dynamicFormMetadataVO = dynamicFormMetadataVOMap.get(record.getTargetFormId());
            if(Objects.nonNull(dynamicFormMetadataVO)) {
                record.setTargetFormName(dynamicFormMetadataVO.getFormName());
            }
            record.setWhetherTargetFormExist(Objects.nonNull(dynamicFormMetadataVO));
            record.setReviewUserIdList(JacksonUtil.jsonToList(record.getReviewUserIds(), Long.class));
            record.setApproveUserIdList(JacksonUtil.jsonToList(record.getApproveUserIds(), Long.class));
        });
        return CommonResponse.success(dataPageVOPage);
    }
}
