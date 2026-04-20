package com.sf.form.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.ding.CustomCardDataDTO;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import com.sf.form.dao.mapper.DynamicDataMapper;
import com.sf.form.model.dto.process.ApplyProcessNodeDTO;
import com.sf.form.model.enums.FormStatusEnum;
import com.sf.form.model.enums.ProcessFormPropertiesEditPermTypeEnum;
import com.sf.form.model.dto.BWaveProcessSubmitDTO;
import com.sf.form.model.dto.DingTalkProcessNodeDTO;
import com.sf.form.model.dto.DingTalkProcessNodeSubmitDTO;
import com.sf.form.model.dto.DynamicDataInsertDTO;
import com.sf.form.model.dto.DynamicDataQueryDTO;
import com.sf.form.model.dto.DynamicFormConfigDTO;
import com.sf.form.model.dto.FormControlConfigDTO;
import com.sf.form.model.entity.BDynamicFormInitiatorPermissions;
import com.sf.form.model.entity.BProcessVersion;
import com.sf.form.model.entity.BWaveProcess;
import com.sf.form.model.entity.BWaveProcessNode;
import com.sf.form.model.entity.DynamicFormMetadata;
import com.sf.form.model.enums.DynamicFormInitiatorPermissionType;
import com.sf.form.model.enums.FormControlType;
import com.sf.form.model.enums.WaveFormDataSourceEnum;
import com.sf.form.model.enums.WaveFormOptionSourceTypeEnum;
import com.sf.form.model.vo.DynamicDataVO;
import com.sf.form.model.vo.DynamicInsertDataVo;
import com.sf.form.model.vo.ProcessConfigInfo;
import com.sf.form.service.IBDynamicFormInitiatorPermissionsService;
import com.sf.form.service.IBProcessDefinitionService;
import com.sf.form.service.IBProcessVersionService;
import com.sf.form.service.IBWaveProcessNodeService;
import com.sf.form.service.IBWaveProcessService;
import com.sf.form.service.IDynamicDataService;
import com.sf.form.service.IDynamicFormMetadataService;
import com.sf.form.service.IDataValidationService;
import com.sf.form.model.enums.ProcessBusTypeEnum;
import com.sf.form.service.feign.SpaceFusionBasicFeignService;
import com.sf.form.validator.DingTalkProcessNodeValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import cn.hutool.core.util.IdUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.sf.core.model.enums.SfProcessStatusEnum;

import java.sql.Timestamp;
import java.util.*;
import java.util.stream.Collectors;
import java.util.LinkedHashMap;

/**
 * 动态数据Service实现类
 * 实现动态SQL生成和数据CRUD操作的核心逻辑
 *
 * @author CodeWave
 * @since 2024-01-01
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DynamicDataServiceImpl implements IDynamicDataService {

    private final DynamicDataMapper dynamicDataMapper;
    private final IDynamicFormMetadataService dynamicFormMetadataService;
    private final ObjectMapper objectMapper;
    private final IDataValidationService dataValidationService;
    private final IBWaveProcessService waveProcessService;
    private final SpaceFusionBasicFeignService spaceFusionBasicFeignService;
    private final IBDynamicFormInitiatorPermissionsService dynamicFormInitiatorPermissionsService;
    private final DingTalkProcessNodeValidator dingTalkProcessNodeValidator;
    private final IBWaveProcessNodeService waveProcessNodeService;
    private final IBProcessVersionService processVersionService;

    @Autowired
    private IBProcessDefinitionService processDefinitionService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DynamicInsertDataVo insertData(Long formId, DynamicDataInsertDTO insertDTO) {
        log.info("开始插入动态表单数据: formId={}", formId);


        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        insertDTO.setOperatorName(userBasicInfoVoMap.get(insertDTO.getOperatorId()).getNickname());


        // 1. 获取表单配置
        DynamicFormMetadata formMetadata = dynamicFormMetadataService.lambdaQuery().eq(DynamicFormMetadata::getId,formId).eq(DynamicFormMetadata::getDelFlag, 0).one();
        if (formMetadata == null) {
            throw new InvalidParamException("表单不存在: " + formId);
        }
        if (!FormStatusEnum.RELEASED.equals(formMetadata.getFormStatus())) {
            throw new InvalidParamException("表单未启用: " + formId);
        }

        DynamicFormConfigDTO formConfig = parseFormConfig(formMetadata.getFormConfig());

        ProcessConfigInfo processConfig = processDefinitionService.getProcessConfigByBusIdAndType(
            formId, ProcessBusTypeEnum.LOW_CODE_BUSINESS.getType());

        Map<String, ProcessFormPropertiesEditPermTypeEnum> allFormEditPermPropertiesMap = new HashMap<>();

        boolean isStartProcess = Objects.nonNull(processConfig);

        if(isStartProcess && CollectionUtil.isNotEmpty(insertDTO.getProcessNodeConfigList())) {
            // 获取当前节点的编辑权限
            Optional<DingTalkProcessNodeSubmitDTO> firstNodeOption = insertDTO.getProcessNodeConfigList().stream().findFirst();
            if (!firstNodeOption.isPresent()) {
                throw new InvalidParamException("流程配置错误！");
            }
            DingTalkProcessNodeSubmitDTO firstNode = firstNodeOption.get();

            allFormEditPermPropertiesMap.putAll(allFormEditPermPropertiesMap(firstNode.getNodeId(), processConfig.getProcessJson()));
        }

        // 2. 数据验证
        IDataValidationService.ValidationResult validationResult = dataValidationService.validateFormData(formConfig, insertDTO, allFormEditPermPropertiesMap, formMetadata);
        if (!validationResult.isValid()) {
            if (validationResult.getFieldErrors() != null && !validationResult.getFieldErrors().isEmpty()) {
                String errorMessage = validationResult.getFieldErrors().entrySet().stream()
                        .map(entry -> String.format("%s: %s", entry.getKey(), entry.getValue()))
                        .collect(Collectors.joining("; "));
                throw new InvalidParamException("数据验证失败: " + errorMessage);
            } else {
                throw new InvalidParamException(validationResult.getMessage());
            }
        }

        // 3. 联动处理已在前端完成，后端只需保存数据

        // 3. 生成主键ID
        Long mainId = Objects.nonNull(insertDTO.getCustomMainId()) ?  insertDTO.getCustomMainId() : IdUtil.getSnowflakeNextId();
        if(isStartProcess && Objects.isNull(insertDTO.getCustomProcessId())) {  // 如果从最外部传进来则使用最外部的
            // 如果开启流程，并且外部没有传进来自定义的流程id，流程id统一在这里生成，因为主表需要保存流程id
            // 生成流程id
            insertDTO.setCustomProcessId(IdUtil.getSnowflakeNextId());
        }
        try {
            // 4. 插入主表数据（处理默认值并过滤已删除字段）
            Map<String, Object> processedMainData = processDataWithDefaults(insertDTO.getMainData(), formConfig, true);
            insertMainTableData(formMetadata.getMainTableName(), mainId, processedMainData, 
                               insertDTO.getOperatorId(), formConfig, insertDTO.getCustomProcessId(),
                                insertDTO.getDataSource());

            // 5. 插入子表数据（处理默认值并过滤已删除字段）
            Map<String, List<Map<String, Object>>> processedSubData = null;
            if (!CollectionUtils.isEmpty(insertDTO.getSubDataList())) {
                processedSubData = processSubDataWithDefaults(insertDTO.getSubDataList(), formConfig);
                insertSubTableData(mainId, processedSubData, insertDTO.getOperatorId(), formConfig);
            }

            log.info("动态表单数据插入成功: formId={}, dataId={}", formId, mainId);

            if(isStartProcess) {
                // 6. 启动审批流程（生成流程节点和提起审批）
                startApprovalProcess(formId, mainId, insertDTO, formMetadata, formConfig, processConfig, userBasicInfoVoMap, processedMainData, processedSubData);
            }

            DynamicInsertDataVo dynamicInsertDataVo = new DynamicInsertDataVo();
            dynamicInsertDataVo.setMainId(mainId);
            dynamicInsertDataVo.setWhetherStartProcess(isStartProcess);
            return dynamicInsertDataVo;

        } catch (Exception e) {
            log.error("插入动态表单数据失败: formId={}", formId, e);
            throw new InvalidParamException("插入数据失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateData(Long formId, Long dataId,Long nodeId, DynamicDataInsertDTO insertDTO) {
        log.info("开始更新动态表单数据: formId={}, dataId={}", formId, dataId);


        // 1. 获取表单配置
        DynamicFormMetadata formMetadata = dynamicFormMetadataService.lambdaQuery().eq(DynamicFormMetadata::getId,formId).eq(DynamicFormMetadata::getDelFlag, 0).one();
        if (formMetadata == null) {
            throw new InvalidParamException("表单不存在: " + formId);
        }

        if (!FormStatusEnum.RELEASED.equals(formMetadata.getFormStatus())) {
            throw new InvalidParamException("表单未启用: " + formId);
        }

        // 2. 检查数据是否存在
        if (dynamicDataMapper.checkRecordExists(formMetadata.getMainTableName(), dataId) == 0) {
            throw new InvalidParamException("数据不存在: " + dataId);
        }

        DynamicFormConfigDTO formConfig = parseFormConfig(formMetadata.getFormConfig());
        Map<String, ProcessFormPropertiesEditPermTypeEnum> allFormEditPermPropertiesMap = new HashMap<>();
        // nodeId不为空的话，校验编辑，重新对流程的refInfo赋值
        BWaveProcess waveProcess = null;
        if(Objects.nonNull(nodeId)){
            BWaveProcessNode waveProcessNode = waveProcessNodeService.lambdaQuery().eq(BWaveProcessNode::getId, nodeId).one();
            if(Objects.isNull(waveProcessNode)){
                throw new InvalidParamException("流程节点不存在: " + nodeId);
            }
            waveProcess = waveProcessService.lambdaQuery().eq(BWaveProcess::getId, waveProcessNode.getProcessId()).one();
            Long processVersionId = waveProcess.getProcessVersionId();
            BProcessVersion processVersion = processVersionService.lambdaQuery().eq(BProcessVersion::getId, processVersionId).one();
            allFormEditPermPropertiesMap.putAll(allFormEditPermPropertiesMap(waveProcessNode.getCacheNodeId(), processVersion.getProcessJson()));
        }

        // 3. 数据验证
        IDataValidationService.ValidationResult validationResult = dataValidationService.validateFormData(formConfig, insertDTO, allFormEditPermPropertiesMap, formMetadata);
        if (!validationResult.isValid()) {
            if (validationResult.getFieldErrors() != null && !validationResult.getFieldErrors().isEmpty()) {
                String errorMessage = validationResult.getFieldErrors().entrySet().stream()
                        .map(entry -> String.format("%s: %s", entry.getKey(), entry.getValue()))
                        .collect(Collectors.joining("; "));
                throw new InvalidParamException("数据验证失败: " + errorMessage);
            } else {
                throw new InvalidParamException(validationResult.getMessage());
            }
        }

        // 4. 联动处理已在前端完成，后端只需保存数据

        try {
            // 5. 更新主表数据（处理默认值并过滤已删除字段）
            Map<String, Object> processedMainData = processDataWithDefaults(insertDTO.getMainData(), formConfig, true);
            updateMainTableData(formMetadata.getMainTableName(), dataId, processedMainData, 
                               insertDTO.getOperatorId(), formConfig);

            Map<String, List<Map<String, Object>>> processedSubData = null;
            // 6. 更新子表数据（精确更新传入的字段）
            if (!CollectionUtils.isEmpty(insertDTO.getSubDataList())) {
                processedSubData = processSubDataWithDefaults(insertDTO.getSubDataList(), formConfig);
                updateSubTableData(dataId, processedSubData, insertDTO.getOperatorId(), formConfig);
            }

            log.info("动态表单数据更新成功: formId={}, dataId={}", formId, dataId);

            if(Objects.nonNull(nodeId)) {
                // 重新查询完整的数据
                boolean includeSubTables = !CollectionUtils.isEmpty(insertDTO.getSubDataList());
                DynamicDataVO dynamicDataVO = getDataById(formId, dataId, includeSubTables);
                Map<String, Object> mainDataResult = dynamicDataVO.getMainData();
                Map<String, List<Map<String, Object>>> subDataListResult = dynamicDataVO.getSubDataList();

/*            Map<String, Object> mainDataResult = processedMainData;
            Map<String, List<Map<String, Object>>> subDataListResult = processedSubData;*/

                DynamicDataInsertDTO dynamicDataInsertDTOToBuildRefInfo = new DynamicDataInsertDTO();
                dynamicDataInsertDTOToBuildRefInfo.setMainData(mainDataResult);
                dynamicDataInsertDTOToBuildRefInfo.setSubDataList(subDataListResult);
                // 更新流程数据
                // 2. 构建refInfo
                String refInfo = buildRefInfo(formMetadata, dataId, dynamicDataInsertDTOToBuildRefInfo, mainDataResult, subDataListResult);
                waveProcess.setRefInfo(refInfo);
                boolean updated = waveProcessService.updateById(waveProcess);
                if (!updated) {
                    throw new InvalidParamException("更新流程数据失败");
                }
                // 审批
                // 单独校验审批参数
                insertDTO.validateApplyProcessNodeDTO();
                ApplyProcessNodeDTO applyProcessNodeDTO = insertDTO.getApplyProcessNodeDTO();
                applyProcessNodeDTO.setLoginId(insertDTO.getOperatorId());
                CommonResponse<String> applyNodeResp = waveProcessNodeService.applyNode(applyProcessNodeDTO);
                if (!applyNodeResp.isStatus()) {
                    throw new InvalidParamException("审批失败: " + applyNodeResp.getMsg());
                }
            }
            return true;

        } catch (Exception e) {
            log.error("更新动态表单数据失败: formId={}, dataId={}", formId, dataId, e);
            throw new InvalidParamException("更新数据失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteData(Long formId, Long dataId, Long operatorId, boolean commonUser, boolean whetherSystemOpt) {
        log.info("开始删除动态表单数据: formId={}, dataId={}", formId, dataId);

        // 1. 获取表单配置
        DynamicFormMetadata formMetadata = dynamicFormMetadataService.getById(formId);
        if (formMetadata == null) {
            throw new InvalidParamException("表单不存在: " + formId);
        }

        try {
            Map<String, Object> mainDataMap = dynamicDataMapper.selectById(formMetadata.getMainTableName(), dataId);
            if (mainDataMap == null) {
                throw new InvalidParamException("数据不存在: " + dataId);
            }
            Object processIdObj = mainDataMap.get("process_id");
            // 如果是普通用户需要校验userId是不是自己
            if(commonUser || !whetherSystemOpt){
                Object userIdObj = mainDataMap.get("user_id");
                Long userId = (Long)userIdObj;
                if(!operatorId.equals(userId)){
                    throw new InvalidParamException("无权限删除该数据: " + dataId);
                }
            }

            // 2. 逻辑删除主表数据
            int mainDeleted = dynamicDataMapper.logicDeleteById(formMetadata.getMainTableName(), dataId, operatorId);
            
            // 3. 逻辑删除子表数据
            DynamicFormConfigDTO formConfig = parseFormConfig(formMetadata.getFormConfig());
            deleteSubTableData(dataId, operatorId, formConfig);

            log.info("动态表单数据删除: formId={}, dataId={}, deleted={}", formId, dataId, mainDeleted > 0);
            if(mainDeleted <= 0){
                log.error("删除数据失败: formId={}, dataId={}", formId, dataId);
                throw new InvalidParamException(String.format("删除数据失败: formId={}, dataId={}", formId, dataId));
            }

            if(Objects.nonNull(processIdObj)){
                Long processId = (Long)processIdObj;
                CommonResponse<?> commonResponse = waveProcessService.cancelProcess(processId);
                if(!commonResponse.isStatus()){
                    log.error("取消流程失败: formId={}, dataId={}", formId, dataId);
                    throw new InvalidParamException(String.format("取消流程失败: formId={}, dataId={}", formId, dataId));
                }
            }
            return true;
        } catch (Exception e) {
            log.error("删除动态表单数据失败: formId={}, dataId={}", formId, dataId, e);
            throw new InvalidParamException("删除数据失败: " + e.getMessage());
        }
    }

    @Override
    public DynamicDataVO getDataById(Long formId, Long dataId, Boolean includeSubTables) {
        log.debug("查询动态表单数据详情: formId={}, dataId={}", formId, dataId);

        // 1. 获取表单配置
        DynamicFormMetadata formMetadata = dynamicFormMetadataService.getById(formId);
        if (formMetadata == null) {
            throw new InvalidParamException("表单不存在: " + formId);
        }

        // 2. 解析表单配置
        DynamicFormConfigDTO formConfig = parseFormConfig(formMetadata.getFormConfig());

        // 3. 查询主表数据
        Map<String, Object> mainData = dynamicDataMapper.selectById(formMetadata.getMainTableName(), dataId);
        if (mainData == null) {
            throw new InvalidParamException("数据不存在: " + dataId);
        }

        // 4. 过滤已删除字段的数据
        Map<String, Object> filteredMainData = filterDeletedFieldData(mainData, formConfig, true);

        Timestamp createTime = (Timestamp) mainData.get("create_time");
        Timestamp updateTime = (Timestamp) mainData.get("update_time");
        // 5. 构建返回对象
        DynamicDataVO dataVO = new DynamicDataVO()
                .setId(dataId)
                .setMainData(filteredMainData)
                .setFormName(formMetadata.getFormName())
                .setMainTableName(formMetadata.getMainTableName())
                .setCreateBy((Long) mainData.get("create_by"))
                .setCreateTime(createTime != null ? createTime.toLocalDateTime() : null)
                .setUpdateBy((Long) mainData.get("update_by"))
                .setUpdateTime((updateTime != null ? updateTime.toLocalDateTime() : null))
                .setProcessId(Objects.nonNull(mainData.get("process_id")) ? (Long) mainData.get("process_id") : null)
                .setOldProcessRecord(Objects.nonNull(mainData.get("old_process_record")) ? mainData.get("old_process_record").toString() : null);

        // 6. 查询流程状态
/*        BWaveProcess process = waveProcessService.lambdaQuery()
                .eq(BWaveProcess::getRefId, dataId)
                .eq(BWaveProcess::getBusId, formId)
                .eq(BWaveProcess::getBusType, ProcessBusTypeEnum.LOW_CODE_BUSINESS)
                .one();
        if (process != null && process.getProcessStatus() != null) {
            dataVO.setProcessStatus(process.getProcessStatus());
        }*/

        // 7. 查询子表数据
        if (includeSubTables != null && includeSubTables) {
            Map<String, List<Map<String, Object>>> subDataMap = querySubTableData(dataId, formConfig);
            // 过滤子表数据中的已删除字段
            Map<String, List<Map<String, Object>>> filteredSubDataMap = filterDeletedFieldSubData(subDataMap, formConfig);
            dataVO.setSubDataList(filteredSubDataMap);
        }

        return dataVO;
    }

    @Override
    public IPage<DynamicDataVO> queryDataPage(Long formId, DynamicDataQueryDTO queryDTO) {
        log.debug("分页查询动态表单数据: formId={}, page={}/{}", formId, queryDTO.getPageNum(), queryDTO.getPageSize());

        // 1. 获取表单配置
        DynamicFormMetadata formMetadata = dynamicFormMetadataService.getById(formId);
        if (formMetadata == null) {
            throw new InvalidParamException("表单不存在: " + formId);
        }

        DynamicFormConfigDTO formConfig = parseFormConfig(formMetadata.getFormConfig());

        // 2. 构建查询SQL
        String selectSql = buildSelectSql(formMetadata.getMainTableName(), queryDTO, formConfig);
        String countSql = buildCountSql(formMetadata.getMainTableName(), queryDTO, formConfig);

        // 3. 执行查询
        List<Map<String, Object>> resultList = dynamicDataMapper.selectData(selectSql);
        Long total = dynamicDataMapper.selectDataCount(countSql);

        // 4. 收集流程id列表
        List<Long> processIdList = resultList.stream()
                .map(data -> Objects.nonNull(data.get("process_id")) ? (Long) data.get("process_id") : null)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        
        // 5. 批量查询流程状态
        Map<Long, BWaveProcess> processMap = new HashMap<>();
        if (!CollectionUtils.isEmpty(processIdList)) {
            List<BWaveProcess> processList = waveProcessService.lambdaQuery()
                    .in(BWaveProcess::getId, processIdList)
                    .eq(BWaveProcess::getBusId, formId)
                    .eq(BWaveProcess::getBusType, ProcessBusTypeEnum.LOW_CODE_BUSINESS)
                    .list();
            
            // 转成Map，key=refId, value=processStatus
            processMap = processList.stream()
                    .filter(process -> process.getId() != null && process.getProcessStatus() != null)
                    .collect(Collectors.toMap(
                            BWaveProcess::getId,
                            x -> x
                    ));
        }
        
        // 6. 构建分页结果
        final Map<Long, BWaveProcess> finalProcessMap = processMap;
        Page<DynamicDataVO> page = new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize(), total);
        List<DynamicDataVO> voList = resultList.stream().map(data -> {
            DynamicDataVO vo = convertToDataVO(data, formMetadata, formConfig);
            
            // 设置流程状态
            Long processId = (Long) data.get("process_id");
            if (processId != null) {
                BWaveProcess waveProcess = finalProcessMap.get(processId);
                if (Objects.nonNull(waveProcess)) {
                    vo.setProcessStatus(waveProcess.getProcessStatus());
                    vo.setProcessStartTime(waveProcess.getCreateAt());
                }
            }
            
            // 查询子表数据
            if (queryDTO.getIncludeSubTables() != null && queryDTO.getIncludeSubTables()) {
                Map<String, List<Map<String, Object>>> subDataMap = querySubTableData((Long) data.get("id"), formConfig);
                // 过滤子表数据中的已删除字段
                Map<String, List<Map<String, Object>>> filteredSubDataMap = filterDeletedFieldSubData(subDataMap, formConfig);
                vo.setSubDataList(filteredSubDataMap);
            }
            
            return vo;
        }).collect(Collectors.toList());

        page.setRecords(voList);
        return page;
    }

    @Override
    public Long countData(Long formId, Map<String, Object> queryConditions, Boolean whetherUserData) {
        DynamicFormMetadata formMetadata = dynamicFormMetadataService.getById(formId);
        if (formMetadata == null) {
            throw new InvalidParamException("表单不存在: " + formId);
        }

        DynamicFormConfigDTO formConfig = parseFormConfig(formMetadata.getFormConfig());
        
        DynamicDataQueryDTO queryDTO = new DynamicDataQueryDTO();
        queryDTO.setQueryConditions(queryConditions);
        queryDTO.setWhetherUserData(whetherUserData != null ? whetherUserData : false);
        
        // 处理whetherUserData逻辑：管理员强制设置为false，普通用户设置userId
        processWhetherUserDataInService(queryDTO);
        
        String countSql = buildCountSql(formMetadata.getMainTableName(), queryDTO, formConfig);
        return dynamicDataMapper.selectDataCount(countSql);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchDeleteData(Long formId, Long[] dataIds, Long operatorId, boolean commonUser, boolean whetherSystemOpt) {
        int successCount = 0;
        for (Long dataId : dataIds) {
            try {
                if (deleteData(formId, dataId, operatorId, commonUser, whetherSystemOpt)) {
                    successCount++;
                }
            } catch (Exception e) {
                log.warn("批量删除数据失败: dataId={}, error={}", dataId, e.getMessage());
                throw new InvalidParamException("批量删除数据失败: " + e.getMessage());
            }
        }
        return successCount;
    }

    @Override
    public Map<String, Object> exportData(Long formId, DynamicDataQueryDTO queryDTO) {
        log.info("开始导出表单数据: formId={}", formId);
        
        try {
            // 1. 获取表单配置
            DynamicFormMetadata formMetadata = dynamicFormMetadataService.getById(formId);
            if (formMetadata == null) {
                throw new InvalidParamException("表单不存在: " + formId);
            }
            
            DynamicFormConfigDTO formConfig = parseFormConfig(formMetadata.getFormConfig());
            
            // 2. 查询所有数据（不分页）
            queryDTO.setPageNum(1);
            queryDTO.setPageSize(100000); // 设置一个较大的值
            queryDTO.setIncludeSubTables(true); // 包含子表数据
            
            IPage<DynamicDataVO> dataPage = queryDataPage(formId, queryDTO);
            List<DynamicDataVO> dataList = dataPage.getRecords();
            
            if (CollectionUtils.isEmpty(dataList)) {
                throw new InvalidParamException("没有可导出的数据");
            }
            
            // 3. 获取用户信息映射
            Map<Long, UserBasicInfoVo> userBasicInfoMap = new HashMap<>();
            CommonResponse<Map<Long, UserBasicInfoVo>> userMapResponse = spaceFusionBasicFeignService.userBasicMap();
            if (userMapResponse.isStatus() && userMapResponse.getInfo() != null) {
                userBasicInfoMap = userMapResponse.getInfo();
            }
            
            // 4. 构建导出数据
            List<Map<String, Object>> exportDataList = buildExportData(dataList, formConfig, userBasicInfoMap);
            
            // 5. 构建Excel表头
            List<String> headers = buildExportHeaders(formConfig);
            
            Map<String, Object> result = new HashMap<>();
            result.put("headers", headers);
            result.put("data", exportDataList);
            result.put("formName", formMetadata.getFormName());
            
            log.info("表单数据导出成功: formId={}, 记录数={}", formId, exportDataList.size());
            return result;
            
        } catch (Exception e) {
            log.error("导出表单数据失败: formId={}", formId, e);
            throw new InvalidParamException("导出数据失败: " + e.getMessage());
        }
    }
    
    /**
     * 构建导出表头
     */
    private List<String> buildExportHeaders(DynamicFormConfigDTO formConfig) {
        List<String> headers = new ArrayList<>();
        
        // 1. 序号
        headers.add("序号");
        
        // 2. 主表字段（排除TABLE和CUSTOM_TABLE类型）
        List<FormControlConfigDTO> mainControls = formConfig.getControlConfigs().stream()
                .filter(control -> !FormControlType.TABLE.equals(control.getControlType()))
                .filter(control -> !FormControlType.CUSTOM_TABLE.equals(control.getControlType()))
                .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))
                .sorted((c1, c2) -> {
                    Integer order1 = c1.getSortOrder() != null ? c1.getSortOrder() : 0;
                    Integer order2 = c2.getSortOrder() != null ? c2.getSortOrder() : 0;
                    return order1.compareTo(order2);
                })
                .collect(Collectors.toList());
        
        for (FormControlConfigDTO control : mainControls) {
            headers.add(control.getLabel());
        }
        
        // 3. 发起人
        headers.add("发起人");
        
        // 4. 审批状态
        headers.add("审批状态");
        
        // 5. 子表字段
        List<FormControlConfigDTO> tableControls = formConfig.getControlConfigs().stream()
                .filter(control -> FormControlType.TABLE.equals(control.getControlType()))
                .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))
                .collect(Collectors.toList());
        
        for (FormControlConfigDTO tableControl : tableControls) {
            if (tableControl.getTableConfig() != null && !CollectionUtils.isEmpty(tableControl.getTableConfig().getControls())) {
                List<FormControlConfigDTO> subControls = tableControl.getTableConfig().getControls().stream()
                        .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))
                        .sorted((c1, c2) -> {
                            Integer order1 = c1.getSortOrder() != null ? c1.getSortOrder() : 0;
                            Integer order2 = c2.getSortOrder() != null ? c2.getSortOrder() : 0;
                            return order1.compareTo(order2);
                        })
                        .collect(Collectors.toList());
                
                for (FormControlConfigDTO subControl : subControls) {
                    headers.add(subControl.getLabel());
                }
            }
        }
        
        return headers;
    }
    
    /**
     * 构建导出数据
     * 如果有子表数据，需要平铺展示（每条子表记录一行，主表字段重复）
     */
    private List<Map<String, Object>> buildExportData(List<DynamicDataVO> dataList, 
                                                      DynamicFormConfigDTO formConfig,
                                                      Map<Long, UserBasicInfoVo> userBasicInfoMap) {
        List<Map<String, Object>> exportDataList = new ArrayList<>();
        int sequenceNumber = 1;
        
        // 获取主表控件配置（排除TABLE和CUSTOM_TABLE类型）
        List<FormControlConfigDTO> mainControls = formConfig.getControlConfigs().stream()
                .filter(control -> !FormControlType.TABLE.equals(control.getControlType()))
                .filter(control -> !FormControlType.CUSTOM_TABLE.equals(control.getControlType()))
                .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))
                .sorted((c1, c2) -> {
                    Integer order1 = c1.getSortOrder() != null ? c1.getSortOrder() : 0;
                    Integer order2 = c2.getSortOrder() != null ? c2.getSortOrder() : 0;
                    return order1.compareTo(order2);
                })
                .collect(Collectors.toList());
        
        // 获取子表控件配置
        List<FormControlConfigDTO> tableControls = formConfig.getControlConfigs().stream()
                .filter(control -> FormControlType.TABLE.equals(control.getControlType()))
                .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))
                .collect(Collectors.toList());
        
        for (DynamicDataVO dataVO : dataList) {
            Map<String, Object> mainData = dataVO.getMainData();
            
            // 检查是否有子表数据，计算最大行数
            int maxSubRows = 0;
            Map<String, List<Map<String, Object>>> subDataMap = new HashMap<>();
            
            if (!CollectionUtils.isEmpty(dataVO.getSubDataList())) {
                for (FormControlConfigDTO tableControl : tableControls) {
                    String subTableName = tableControl.getTableConfig().getTableName();
                    List<Map<String, Object>> subDataList = dataVO.getSubDataList().get(subTableName);
                    
                    if (!CollectionUtils.isEmpty(subDataList)) {
                        maxSubRows = Math.max(maxSubRows, subDataList.size());
                        subDataMap.put(subTableName, subDataList);
                    }
                }
            }
            
            // 如果有子表数据，按照最大行数生成行；否则只生成一行
            int rowsToGenerate = maxSubRows > 0 ? maxSubRows : 1;
            
            for (int i = 0; i < rowsToGenerate; i++) {
                Map<String, Object> row = new LinkedHashMap<>();
                
                // 序号
                row.put("序号", sequenceNumber++);
                
                // 主表字段
                for (FormControlConfigDTO control : mainControls) {
                    String fieldName = control.getFieldName();
                    Object value = mainData.get(fieldName);
                    row.put(control.getLabel(), formatExportValue(control, value, userBasicInfoMap));
                }
                
                // 发起人
                Long userId = (Long) mainData.get("user_id");
                String initiatorName = "";
                if (userId != null && userBasicInfoMap.containsKey(userId)) {
                    initiatorName = userBasicInfoMap.get(userId).getNickname();
                }
                row.put("发起人", initiatorName);
                
                // 审批状态
                String processStatus = "";
                if (dataVO.getProcessStatus() != null) {
                    processStatus = dataVO.getProcessStatus().getDesc();
                }
                row.put("审批状态", processStatus);
                
                // 子表字段
                for (FormControlConfigDTO tableControl : tableControls) {
                    if (tableControl.getTableConfig() != null && !CollectionUtils.isEmpty(tableControl.getTableConfig().getControls())) {
                        String subTableName = tableControl.getTableConfig().getTableName();
                        List<Map<String, Object>> subDataList = subDataMap.get(subTableName);
                        
                        List<FormControlConfigDTO> subControls = tableControl.getTableConfig().getControls().stream()
                                .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))
                                .sorted((c1, c2) -> {
                                    Integer order1 = c1.getSortOrder() != null ? c1.getSortOrder() : 0;
                                    Integer order2 = c2.getSortOrder() != null ? c2.getSortOrder() : 0;
                                    return order1.compareTo(order2);
                                })
                                .collect(Collectors.toList());
                        
                        for (FormControlConfigDTO subControl : subControls) {
                            String fieldName = subControl.getFieldName();
                            Object value = "";
                            
                            // 如果有子表数据，且当前行索引小于子表数据大小，则获取对应值
                            if (subDataList != null && i < subDataList.size()) {
                                Map<String, Object> subRow = subDataList.get(i);
                                value = subRow.get(fieldName);
                            }
                            
                            row.put(subControl.getLabel(), formatExportValue(subControl, value, userBasicInfoMap));
                        }
                    }
                }
                
                exportDataList.add(row);
            }
        }
        
        return exportDataList;
    }
    
    /**
     * 格式化导出值
     */
    private String formatExportValue(FormControlConfigDTO control, Object value, Map<Long, UserBasicInfoVo> userBasicInfoMap) {
        if (value == null) {
            return "";
        }
        
        try {
            FormControlType controlType = control.getControlType();
            
            switch (controlType) {
                case RADIO:
                case DROPDOWN_SINGLE:
                    // 单选：将value转换为label
                    if (!CollectionUtils.isEmpty(control.getOptions())) {
                        for (FormControlConfigDTO.OptionDTO option : control.getOptions()) {
                            if (option.getValue().equals(value.toString())) {
                                return option.getLabel();
                            }
                        }
                    }
                    return value.toString();
                    
                case CHECKBOX:
                case DROPDOWN_MULTI:
                    // 多选：将value数组转换为label，用逗号分隔
                    if (!CollectionUtils.isEmpty(control.getOptions())) {
                        List<String> selectedLabels = new ArrayList<>();
                        List<String> selectedValues = new ArrayList<>();
                        
                        if (value instanceof List) {
                            selectedValues = ((List<?>) value).stream()
                                    .map(Object::toString)
                                    .collect(Collectors.toList());
                        } else {
                            try {
                                @SuppressWarnings("unchecked")
                                List<Object> rawList = objectMapper.readValue(value.toString(), List.class);
                                selectedValues = rawList.stream()
                                        .map(Object::toString)
                                        .collect(Collectors.toList());
                            } catch (Exception e) {
                                return value.toString();
                            }
                        }
                        
                        for (String selectedValue : selectedValues) {
                            for (FormControlConfigDTO.OptionDTO option : control.getOptions()) {
                                if (option.getValue().equals(selectedValue)) {
                                    selectedLabels.add(option.getLabel());
                                    break;
                                }
                            }
                        }
                        return String.join(",", selectedLabels);
                    }
                    return value.toString();
                    
                case CONTACT_PERSON:
                    // 单个联系人：显示姓名
                    try {
                        Long userId = Long.parseLong(value.toString());
                        if (userBasicInfoMap.containsKey(userId)) {
                            return userBasicInfoMap.get(userId).getNickname();
                        }
                    } catch (Exception e) {
                        log.warn("解析联系人ID失败: {}", value);
                    }
                    return value.toString();
                    
                case CONTACT_PERSON_MULTI:
                    // 多个联系人：显示姓名，用逗号分隔
                    List<String> names = new ArrayList<>();
                    List<Long> userIds = new ArrayList<>();
                    
                    if (value instanceof List) {
                        userIds = ((List<?>) value).stream()
                                .map(v -> Long.parseLong(v.toString()))
                                .collect(Collectors.toList());
                    } else {
                        try {
                            @SuppressWarnings("unchecked")
                            List<Object> rawList = objectMapper.readValue(value.toString(), List.class);
                            userIds = rawList.stream()
                                    .map(v -> Long.parseLong(v.toString()))
                                    .collect(Collectors.toList());
                        } catch (Exception e) {
                            return value.toString();
                        }
                    }
                    
                    for (Long userId : userIds) {
                        if (userBasicInfoMap.containsKey(userId)) {
                            names.add(userBasicInfoMap.get(userId).getNickname());
                        }
                    }
                    return String.join(",", names);
                    
                case IMAGE:
                case ATTACHMENT:
                    // 图片和附件：显示URL列表
                    if (value instanceof List) {
                        return String.join(",", ((List<?>) value).stream()
                                .map(Object::toString)
                                .collect(Collectors.toList()));
                    }
                    try {
                        @SuppressWarnings("unchecked")
                        List<Object> rawList = objectMapper.readValue(value.toString(), List.class);
                        List<String> urls = rawList.stream()
                                .map(Object::toString)
                                .collect(Collectors.toList());
                        return String.join(",", urls);
                    } catch (Exception e) {
                        return value.toString();
                    }
                    
                case DATE:
                    // 日期：格式化显示
                    return value.toString();
                    
                case DATE_RANGE:
                    // 日期区间：格式化显示
                    if (value instanceof List) {
                        return String.join(" 至 ", ((List<?>) value).stream()
                                .map(Object::toString)
                                .collect(Collectors.toList()));
                    }
                    try {
                        @SuppressWarnings("unchecked")
                        List<Object> rawList = objectMapper.readValue(value.toString(), List.class);
                        List<String> dateRange = rawList.stream()
                                .map(Object::toString)
                                .collect(Collectors.toList());
                        return String.join(" 至 ", dateRange);
                    } catch (Exception e) {
                        return value.toString();
                    }
                    
                default:
                    return value.toString();
            }
        } catch (Exception e) {
            log.warn("格式化导出值失败: controlType={}, value={}", control.getControlType(), value, e);
            return value != null ? value.toString() : "";
        }
    }

    @Override
    public String validateData(Long formId, DynamicDataInsertDTO insertDTO) {
        try {
            DynamicFormMetadata formMetadata = dynamicFormMetadataService.getById(formId);
            if (formMetadata == null) {
                return "表单不存在";
            }

            DynamicFormConfigDTO formConfig = parseFormConfig(formMetadata.getFormConfig());
            
            // 验证主表数据（排除表格类型控件，因为表格=子表）
            List<FormControlConfigDTO> mainControls = formConfig.getControlConfigs().stream()
                    .filter(control -> control.getTableConfig() == null)  // 排除表格类型控件
                    .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))  // 过滤已删除的字段
                    .collect(Collectors.toList());
            
            for (FormControlConfigDTO control : mainControls) {
                Object value = insertDTO.getMainData().get(control.getFieldName());
                
                // 验证必填字段
                if (control.getRequired() != null && control.getRequired()) {
                    if (value == null || (value instanceof String && !StringUtils.hasText((String) value))) {
                        return control.getLabel() + "不能为空";
                    }
                }
                
                // 数据格式验证
                if (value != null) {
                    String validationError = validateFieldValueByType(control, value);
                    if (validationError != null) {
                        return control.getLabel() + ": " + validationError;
                    }
                }
            }
            
            // 验证子表数据
            if (!CollectionUtils.isEmpty(insertDTO.getSubDataList())) {
                for (Map.Entry<String, List<Map<String, Object>>> entry : insertDTO.getSubDataList().entrySet()) {
                    String subTableName = entry.getKey();
                    List<Map<String, Object>> subDataList = entry.getValue();
                    
                    // 获取子表字段配置
                    // 通过表格控件的tableConfig.controls获取子表字段配置
                    List<FormControlConfigDTO> subControls = formConfig.getControlConfigs().stream()
                            .filter(control -> control.getTableConfig() != null)  // 表格类型控件
                            .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))  // 过滤已删除的字段
                            .flatMap(control -> control.getTableConfig().getControls().stream())  // 获取表格内的控件
                            .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))  // 过滤已删除的字段
                            .collect(Collectors.toList());
                    
                    for (int i = 0; i < subDataList.size(); i++) {
                        Map<String, Object> subData = subDataList.get(i);
                        
                        for (FormControlConfigDTO control : subControls) {
                            Object subValue = subData.get(control.getFieldName());
                            
                            // 验证必填字段
                            if (control.getRequired() != null && control.getRequired()) {
                                if (subValue == null || (subValue instanceof String && !StringUtils.hasText((String) subValue))) {
                                    return String.format("子表【%s】第%d行的【%s】不能为空", subTableName, i + 1, control.getLabel());
                                }
                            }
                            
                            // 数据格式验证
                            if (subValue != null) {
                                String validationError = validateFieldValueByType(control, subValue);
                                if (validationError != null) {
                                    return String.format("子表【%s】第%d行的【%s】: %s", subTableName, i + 1, control.getLabel(), validationError);
                                }
                            }
                        }
                    }
                }
            }
            
            return null; // 验证通过
            
        } catch (Exception e) {
            log.error("数据验证失败", e);
            return "数据验证异常: " + e.getMessage();
        }
    }

    public void validOptData(Long formId, Long userId){
        List<BDynamicFormInitiatorPermissions> dynamicFormInitiatorPermissionsList = dynamicFormInitiatorPermissionsService.lambdaQuery().eq(BDynamicFormInitiatorPermissions::getFormId, formId).list();
        CommonResponse<List<Long>> userDeptListResponse = spaceFusionBasicFeignService.getUserDeptList(userId);
        List<Long> allDeptIds = new ArrayList<>();
        if(userDeptListResponse.isStatus()){
            List<Long> deptList = userDeptListResponse.getInfo();
            if(CollectionUtil.isNotEmpty(deptList)) {
                allDeptIds.addAll(deptList);
            }
        }
        if(CollectionUtil.isNotEmpty(dynamicFormInitiatorPermissionsList)) {
            boolean anyMatchUserId = dynamicFormInitiatorPermissionsList.stream().anyMatch(sfWaveResourceInitiatorPermissionVo -> DynamicFormInitiatorPermissionType.SPECIFIC.equals(sfWaveResourceInitiatorPermissionVo.getPermissionType())
                    && sfWaveResourceInitiatorPermissionVo.getUserId().equals(userId));
            // allDeptIds
            boolean anyMatchDeptId = dynamicFormInitiatorPermissionsList.stream().anyMatch(sfWaveResourceInitiatorPermissionVo -> DynamicFormInitiatorPermissionType.SPECIFIC.equals(sfWaveResourceInitiatorPermissionVo.getPermissionType())
                    && allDeptIds.contains(sfWaveResourceInitiatorPermissionVo.getDeptId()));
            boolean anyMatchAll = dynamicFormInitiatorPermissionsList.stream().anyMatch(sfWaveResourceInitiatorPermissionVo -> DynamicFormInitiatorPermissionType.ALL.equals(sfWaveResourceInitiatorPermissionVo.getPermissionType()));
            if(anyMatchUserId || anyMatchDeptId || anyMatchAll){
                return;
            } else {
                throw new InvalidParamException("当前用户无权限处理当前表单数据");
            }
        } else {
            throw new InvalidParamException("当前用户无权限处理当前表单数据");
        }
    }

    @Override
    public List<DynamicDataVO> queryDataList(Long formId, Map<String, Object> queryConditions, Integer limit, Boolean whetherUserData) {
        DynamicDataQueryDTO queryDTO = new DynamicDataQueryDTO();
        queryDTO.setQueryConditions(queryConditions);
        queryDTO.setPageSize(limit != null ? limit : 100);
        queryDTO.setPageNum(1);
        queryDTO.setWhetherUserData(whetherUserData != null ? whetherUserData : false);
        
        // 处理whetherUserData逻辑：管理员强制设置为false，普通用户设置userId
        processWhetherUserDataInService(queryDTO);
        
        IPage<DynamicDataVO> page = queryDataPage(formId, queryDTO);
        return page.getRecords();
    }

    // ============================== 私有方法 ==============================

    /**
     * 解析表单配置JSON
     */
    public DynamicFormConfigDTO parseFormConfig(String formConfigJson) {
        try {
            return objectMapper.readValue(formConfigJson, DynamicFormConfigDTO.class);
        } catch (Exception e) {
            log.error("解析表单配置失败", e);
            throw new InvalidParamException("表单配置格式错误");
        }
    }

    /**
     * 处理查询DTO中的whetherUserData逻辑（Service层）
     * 如果whetherUserData=true，则设置userId为当前登录用户ID
     * 如果是管理员，则强制将whetherUserData设置为false，允许查看所有数据
     */
    private void processWhetherUserDataInService(DynamicDataQueryDTO queryDTO) {
        if (queryDTO != null) {
            // 如果是管理员，强制设置为false，允许查看所有数据
            boolean commonUser = SpaceFusionStpUtil.isCommonUser();
            if (!commonUser) {
                queryDTO.setWhetherUserData(false);
            } else if (Boolean.TRUE.equals(queryDTO.getWhetherUserData())) {
                // 普通用户且whetherUserData=true时，设置userId为当前登录用户ID
                Long loginId = SpaceFusionStpUtil.getLoginId();
                queryDTO.setUserId(loginId);
            }
        }
    }

    /**
     * 插入主表数据
     */
    private void insertMainTableData(String tableName, Long mainId, Map<String, Object> mainData,
                                     Long operatorId, DynamicFormConfigDTO formConfig, Long customProcessId,
                                     WaveFormDataSourceEnum dataSourceEnum) {
        StringBuilder sql = new StringBuilder();
        sql.append("INSERT INTO ").append(tableName).append(" (");
        
        List<String> columns = new ArrayList<>();
        List<String> values = new ArrayList<>();
        
        // 添加系统字段
        columns.add("id");
        values.add(String.valueOf(mainId));
        
        // 添加用户ID字段
        if (operatorId != null) {
            columns.add("user_id");
            values.add(String.valueOf(operatorId));
        }
        
        if (Objects.nonNull(operatorId)) {
            columns.add("create_by");
            values.add("'" + operatorId + "'");
        }

        if (customProcessId != null) {
            columns.add("process_id");
            values.add(String.valueOf(customProcessId));
        }

        if (dataSourceEnum != null) {
            columns.add("data_source");
            values.add(formatValue(dataSourceEnum.getSource()));
        }
        
        // 添加业务字段
        for (Map.Entry<String, Object> entry : mainData.entrySet()) {
            columns.add(entry.getKey());
            values.add(formatValue(entry.getValue()));
        }
        
        sql.append(String.join(", ", columns));
        sql.append(") VALUES (");
        sql.append(String.join(", ", values));
        sql.append(")");
        
        log.debug("插入主表SQL: {}", sql);
        dynamicDataMapper.insertData(sql.toString());

        // 插入数据之后
        // 添加ID字段
        mainData.put("id", mainId);

        // 插入数据之后
        // 添加dataSource字段
        if (dataSourceEnum != null) {
            mainData.put("data_source", dataSourceEnum.getSource());
        }
    }

    /**
     * 更新主表数据
     */
    private void updateMainTableData(String tableName, Long dataId, Map<String, Object> mainData, 
                                     Long operatorId, DynamicFormConfigDTO formConfig) {
        StringBuilder sql = new StringBuilder();
        sql.append("UPDATE ").append(tableName).append(" SET ");
        
        List<String> setClauses = new ArrayList<>();
        
        // 添加业务字段
        for (Map.Entry<String, Object> entry : mainData.entrySet()) {
            setClauses.add(entry.getKey() + " = " + formatValue(entry.getValue()));
        }
        
        // 添加系统字段
        if (Objects.nonNull(operatorId)) {
            setClauses.add("update_by = '" + operatorId + "'");
        }
        setClauses.add("update_time = CURRENT_TIMESTAMP");
        
        sql.append(String.join(", ", setClauses));
        sql.append(" WHERE id = ").append(dataId);
        
        log.debug("更新主表SQL: {}", sql);
        dynamicDataMapper.updateData(sql.toString());
    }

    /**
     * 插入子表数据
     * 只插入未被逻辑删除的子表数据
     */
    private void insertSubTableData(Long mainId, Map<String, List<Map<String, Object>>> subDataList,
                                    Long operatorId, DynamicFormConfigDTO formConfig) {
        // 先过滤出未被逻辑删除的表格控件（表格=子表）
        Set<String> activeSubTableNames = formConfig.getControlConfigs().stream()
                .filter(control -> FormControlType.TABLE.equals(control.getControlType()))
                .filter(control -> control.getTableConfig() != null)  // 表格类型控件
                .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))  // 过滤已删除的字段
                .map(control -> control.getTableConfig().getTableName())  // 使用配置的表名
                .collect(Collectors.toSet());
                
        for (Map.Entry<String, List<Map<String, Object>>> entry : subDataList.entrySet()) {
            String subTableName = entry.getKey();
            List<Map<String, Object>> dataList = entry.getValue();
            
            // 只处理未被逻辑删除的子表
            if (activeSubTableNames.contains(subTableName) && !CollectionUtils.isEmpty(dataList)) {
                for (Map<String, Object> subData : dataList) {
                    insertSingleSubTableData(subTableName, mainId, subData, operatorId);
                }
            } else if (!activeSubTableNames.contains(subTableName)) {
                log.debug("跳过已删除子表的数据插入: {}", subTableName);
            }
        }
    }

    /**
     * 插入单条子表数据
     */
    private void insertSingleSubTableData(String tableName, Long mainId, Map<String, Object> subData, Long operatorId) {
        StringBuilder sql = new StringBuilder();
        sql.append("INSERT INTO ").append(tableName).append(" (");
        
        List<String> columns = new ArrayList<>();
        List<String> values = new ArrayList<>();
        
        // 添加系统字段
        columns.add("id");
        String id = String.valueOf(IdUtil.getSnowflakeNextId());
        values.add(id);

        
        columns.add("main_id");
        values.add(String.valueOf(mainId));

        
        // 添加用户ID字段
        if (operatorId != null) {
            columns.add("user_id");
            values.add(String.valueOf(operatorId));
        }
        
        if (Objects.nonNull(operatorId)) {
            columns.add("create_by");
            values.add("'" + operatorId + "'");
        }
        
        // 添加业务字段
        for (Map.Entry<String, Object> entry : subData.entrySet()) {
            columns.add(entry.getKey());
            values.add(formatValue(entry.getValue()));
        }
        
        sql.append(String.join(", ", columns));
        sql.append(") VALUES (");
        sql.append(String.join(", ", values));
        sql.append(")");
        
        log.debug("插入子表SQL: {}", sql);
        dynamicDataMapper.insertData(sql.toString());

        // 插入数据之后
         // 添加ID字段
        subData.put("id", id);
         // 添加主表ID字段
        subData.put("main_id", String.valueOf(mainId));
    }

    /**
     * 删除子表数据
     * 只删除未被逻辑删除的子表数据
     */
    private void deleteSubTableData(Long mainId, Long operatorId, DynamicFormConfigDTO formConfig) {
        // 先过滤出未被逻辑删除的表格控件（表格=子表）
        Set<String> activeSubTableNames = formConfig.getControlConfigs().stream()
                .filter(control -> FormControlType.TABLE.equals(control.getControlType()))
                .filter(control -> control.getTableConfig() != null)  // 表格类型控件
                .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))  // 过滤已删除的字段
                .map(control -> control.getTableConfig().getTableName())  // 使用配置的表名
                .collect(Collectors.toSet());

        for (String subTableName : activeSubTableNames) {
            dynamicDataMapper.logicDeleteSubDataByMainId(subTableName, mainId, operatorId);
        }
    }

    /**
     * 更新子表数据（精确更新传入的字段）
     * 根据记录的id判断是更新还是插入，支持null值更新
     */
    private void updateSubTableData(Long mainId, Map<String, List<Map<String, Object>>> subDataList,
                                    Long operatorId, DynamicFormConfigDTO formConfig) {
        if (CollectionUtils.isEmpty(subDataList)) {
            return;
        }

        // 先过滤出未被逻辑删除的表格控件（表格=子表）
        Set<String> activeSubTableNames = formConfig.getControlConfigs().stream()
                .filter(control -> FormControlType.TABLE.equals(control.getControlType()))
                .filter(control -> control.getTableConfig() != null)
                .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))
                .map(control -> control.getTableConfig().getTableName())
                .collect(Collectors.toSet());

        // 获取子表字段配置
        Map<String, List<FormControlConfigDTO>> subTableFieldsMap = formConfig.getControlConfigs().stream()
                .filter(control -> FormControlType.TABLE.equals(control.getControlType()))
                .filter(control -> control.getTableConfig() != null)
                .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))
                .collect(Collectors.toMap(
                        control -> control.getTableConfig().getTableName(),
                        control -> control.getTableConfig().getControls().stream()
                                .filter(c -> !Boolean.TRUE.equals(c.getDeleted()))
                                .collect(Collectors.toList())
                ));

        for (Map.Entry<String, List<Map<String, Object>>> entry : subDataList.entrySet()) {
            String subTableName = entry.getKey();
            List<Map<String, Object>> dataList = entry.getValue();

            // 只处理未被逻辑删除的子表
            if (!activeSubTableNames.contains(subTableName)) {
                log.debug("跳过已删除子表的数据更新: {}", subTableName);
                continue;
            }

            if (CollectionUtils.isEmpty(dataList)) {
                continue;
            }

            // 获取现有的子表数据
            List<Map<String, Object>> existingDataList = dynamicDataMapper.selectSubDataByMainId(subTableName, mainId);
            Map<Long, Map<String, Object>> existingDataMap = existingDataList.stream()
                    .collect(Collectors.toMap(
                            data -> ((Number) data.get("id")).longValue(),
                            data -> data,
                            (d1, d2) -> d1
                    ));

            // 处理每条传入的数据
            for (Map<String, Object> subData : dataList) {
                Object idObj = subData.get("id");
                
                if (idObj != null) {
                    // 有id，尝试更新现有记录
                    Long id = ((Number) idObj).longValue();
                    
                    if (existingDataMap.containsKey(id)) {
                        // 记录存在，执行更新
                        updateSingleSubTableData(subTableName, id, subData, operatorId, subTableFieldsMap.get(subTableName));
                        log.debug("更新子表记录: table={}, id={}", subTableName, id);
                    } else {
                        // 记录不存在，插入新记录
                        insertSingleSubTableData(subTableName, mainId, subData, operatorId);
                        log.debug("插入新的子表记录: table={}", subTableName);
                    }
                } else {
                    // 没有id，插入新记录
                    insertSingleSubTableData(subTableName, mainId, subData, operatorId);
                    log.debug("插入新的子表记录（无id）: table={}", subTableName);
                }
            }
        }
    }

    /**
     * 更新单条子表数据
     * 只更新传入的字段，支持null值
     */
    private void updateSingleSubTableData(String tableName, Long id, Map<String, Object> subData, 
                                         Long operatorId, List<FormControlConfigDTO> fieldConfigs) {
        if (CollectionUtils.isEmpty(subData)) {
            return;
        }

        StringBuilder sql = new StringBuilder();
        sql.append("UPDATE ").append(tableName).append(" SET ");

        List<String> setClauses = new ArrayList<>();

        // 获取允许更新的字段列表
        Set<String> allowedFields = new HashSet<>();
        if (fieldConfigs != null) {
            allowedFields = fieldConfigs.stream()
                    .map(FormControlConfigDTO::getFieldName)
                    .collect(Collectors.toSet());
        }

        // 添加业务字段（只更新传入的字段）
        for (Map.Entry<String, Object> entry : subData.entrySet()) {
            String fieldName = entry.getKey();
            Object value = entry.getValue();

            // 跳过id、main_id等系统字段
            if ("id".equals(fieldName) || "main_id".equals(fieldName)) {
                continue;
            }

            // 只更新有效字段
            if (allowedFields.isEmpty() || allowedFields.contains(fieldName)) {
                setClauses.add(fieldName + " = " + formatValue(value));
            }
        }

        // 添加系统字段
        if (Objects.nonNull(operatorId)) {
            setClauses.add("update_by = '" + operatorId + "'");
        }
        setClauses.add("update_time = CURRENT_TIMESTAMP");

        if (setClauses.isEmpty()) {
            log.debug("没有需要更新的字段: table={}, id={}", tableName, id);
            return;
        }

        sql.append(String.join(", ", setClauses));
        sql.append(" WHERE id = ").append(id).append(" AND del_flag = 0");

        log.debug("更新子表SQL: {}", sql);
        dynamicDataMapper.updateData(sql.toString());
    }

    /**
     * 查询子表数据
     * 只查询未被逻辑删除的子表数据
     */
    private Map<String, List<Map<String, Object>>> querySubTableData(Long mainId, DynamicFormConfigDTO formConfig) {
        Map<String, List<Map<String, Object>>> subDataMap = new HashMap<>();
        
        // 先过滤出未被逻辑删除的表格控件（表格=子表）
        Set<String> activeSubTableNames = formConfig.getControlConfigs().stream()
                .filter(control -> FormControlType.TABLE.equals(control.getControlType()))
                .filter(control -> control.getTableConfig() != null)  // 表格类型控件
                .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))  // 过滤已删除的字段
                .map(control -> control.getTableConfig().getTableName())  // 使用字段名作为子表名
                .collect(Collectors.toSet());
        
        // 只查询未删除的子表数据
        for (String subTableName : activeSubTableNames) {
                List<Map<String, Object>> subDataList = dynamicDataMapper.selectSubDataByMainId(
                        subTableName, mainId);
                // 对子表数据进行字段过滤，移除已删除字段的数据
                List<Map<String, Object>> filteredSubDataList = subDataList.stream()
                        .map(subDataRow -> filterDeletedFieldSubData(
                                java.util.Collections.singletonMap(subTableName, 
                                        java.util.Collections.singletonList(subDataRow)), formConfig)
                                .get(subTableName).get(0))
                        .collect(Collectors.toList());
                
                subDataMap.put(subTableName, filteredSubDataList);
            }
        
        return subDataMap;
    }

    /**
     * 构建查询SQL
     */
    private String buildSelectSql(String mainTableName, DynamicDataQueryDTO queryDTO, DynamicFormConfigDTO formConfig) {
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT * FROM ").append(mainTableName);
        sql.append(" WHERE del_flag = 0");
        
        // 添加userId查询条件（当whetherUserData=true时）
        if (Boolean.TRUE.equals(queryDTO.getWhetherUserData()) && queryDTO.getUserId() != null) {
            sql.append(" AND (user_id = ").append(formatValue(queryDTO.getUserId()))
               .append(" OR EXISTS (SELECT 1 FROM b_wave_process tt1 ")
               .append("INNER JOIN b_wave_process_node tt2 ON tt2.process_id = tt1.id ")
               .append("WHERE tt1.id = ").append(mainTableName).append(".process_id ")
               .append("AND tt2.user_id = ").append(formatValue(queryDTO.getUserId())).append("))");
        }
        
        // 添加查询条件
        if (!CollectionUtils.isEmpty(queryDTO.getQueryConditions())) {
            for (Map.Entry<String, Object> entry : queryDTO.getQueryConditions().entrySet()) {
                sql.append(" AND ").append(entry.getKey()).append(" = ").append(formatValue(entry.getValue()));
            }
        }
        
        // 添加高级查询条件
        if (!CollectionUtils.isEmpty(queryDTO.getAdvancedConditions())) {
            for (DynamicDataQueryDTO.QueryCondition condition : queryDTO.getAdvancedConditions()) {
                sql.append(" ").append(condition.getLogicOperator()).append(" ");
                sql.append(buildConditionSql(condition));
            }
        }
        
        // 添加排序
        if (!CollectionUtils.isEmpty(queryDTO.getSortFields())) {
            sql.append(" ORDER BY ");
            List<String> orderClauses = queryDTO.getSortFields().stream()
                    .map(sort -> sort.getFieldName() + " " + sort.getDirection())
                    .collect(Collectors.toList());
            sql.append(String.join(", ", orderClauses));
        } else {
            sql.append(" ORDER BY create_time DESC");
        }
        
        // 添加分页
        int offset = (queryDTO.getPageNum() - 1) * queryDTO.getPageSize();
        sql.append(" LIMIT ").append(queryDTO.getPageSize()).append(" OFFSET ").append(offset);
        
        return sql.toString();
    }

    /**
     * 构建统计SQL
     */
    private String buildCountSql(String mainTableName, DynamicDataQueryDTO queryDTO, DynamicFormConfigDTO formConfig) {
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT COUNT(*) FROM ").append(mainTableName);
        sql.append(" WHERE del_flag = 0");
        
        // 添加userId查询条件（当whetherUserData=true时）
        if (Boolean.TRUE.equals(queryDTO.getWhetherUserData()) && queryDTO.getUserId() != null) {
            sql.append(" AND (user_id = ").append(formatValue(queryDTO.getUserId()))
               .append(" OR EXISTS (SELECT 1 FROM b_wave_process tt1 ")
               .append("INNER JOIN b_wave_process_node tt2 ON tt2.process_id = tt1.id ")
               .append("WHERE tt1.id = ").append(mainTableName).append(".process_id ")
               .append("AND tt2.user_id = ").append(formatValue(queryDTO.getUserId())).append("))");
        }
        
        // 添加查询条件
        if (!CollectionUtils.isEmpty(queryDTO.getQueryConditions())) {
            for (Map.Entry<String, Object> entry : queryDTO.getQueryConditions().entrySet()) {
                sql.append(" AND ").append(entry.getKey()).append(" = ").append(formatValue(entry.getValue()));
            }
        }
        
        // 添加高级查询条件
        if (!CollectionUtils.isEmpty(queryDTO.getAdvancedConditions())) {
            for (DynamicDataQueryDTO.QueryCondition condition : queryDTO.getAdvancedConditions()) {
                sql.append(" ").append(condition.getLogicOperator()).append(" ");
                sql.append(buildConditionSql(condition));
            }
        }
        
        return sql.toString();
    }

    /**
     * 构建条件SQL
     */
    private String buildConditionSql(DynamicDataQueryDTO.QueryCondition condition) {
        StringBuilder sql = new StringBuilder();
        sql.append(condition.getFieldName()).append(" ");
        
        switch (condition.getOperator().toUpperCase()) {
            case "LIKE":
                // PostgreSQL使用ILIKE进行大小写不敏感查询
                // 注意：这里应该对值进行安全处理，防止SQL注入
                String likeValue = condition.getValue().toString().replace("'", "''");
                sql.append("ILIKE '%").append(likeValue).append("%'");
                break;
            case "IN":
                if (condition.getValue() instanceof Collection) {
                    Collection<?> values = (Collection<?>) condition.getValue();
                    String inValues = values.stream()
                            .map(this::formatValue)
                            .collect(Collectors.joining(", "));
                    sql.append("IN (").append(inValues).append(")");
                }
                break;
            case "BETWEEN":
                sql.append("BETWEEN ").append(formatValue(condition.getValue()))
                   .append(" AND ").append(formatValue(condition.getValue2()));
                break;
            default:
                sql.append(condition.getOperator()).append(" ").append(formatValue(condition.getValue()));
        }
        
        return sql.toString();
    }

    /**
     * 格式化值为SQL字符串
     * PostgreSQL适配版本
     */
    private String formatValue(Object value) {
        if (value == null) {
            return "NULL";
        }
        if (value instanceof String) {
            return "'" + ((String) value).replace("'", "''") + "'";
        }
        if (value instanceof Number) {
            return value.toString();
        }
        if (value instanceof Boolean) {
            // PostgreSQL使用true/false，不是1/0
            return ((Boolean) value) ? "true" : "false";
        }
        // 日期时间类型处理
        if (value instanceof java.time.LocalDateTime) {
            return "'" + value.toString() + "'";
        }
        if (value instanceof java.time.LocalDate) {
            return "'" + value.toString() + "'";
        }
        if (value instanceof java.sql.Timestamp) {
            return "'" + value.toString() + "'";
        }
        // 其他类型转为字符串
        return "'" + value.toString().replace("'", "''") + "'";
    }

    /**
     * 转换为DynamicDataVO
     */
    private DynamicDataVO convertToDataVO(Map<String, Object> data, DynamicFormMetadata formMetadata) {
        Timestamp createTime = (Timestamp) data.get("create_time");
        Timestamp updateTime = (Timestamp) data.get("update_time");
        return new DynamicDataVO()
                .setId((Long) data.get("id"))
                .setMainData(data)
                .setFormName(formMetadata.getFormName())
                .setMainTableName(formMetadata.getMainTableName())
                .setCreateBy((Long) data.get("create_by"))
                .setCreateTime(createTime != null ? createTime.toLocalDateTime() : null)
                .setUpdateBy((Long) data.get("update_by"))
                .setUpdateTime((updateTime != null ? updateTime.toLocalDateTime() : null));
    }

    /**
     * 转换为DynamicDataVO (带已删除字段过滤)
     */
    private DynamicDataVO convertToDataVO(Map<String, Object> data, DynamicFormMetadata formMetadata, DynamicFormConfigDTO formConfig) {
        // 过滤已删除字段的数据
        Map<String, Object> filteredData = filterDeletedFieldData(data, formConfig, true);
        Timestamp createTime = (Timestamp) data.get("create_time");
        Timestamp updateTime = (Timestamp) data.get("update_time");
        return new DynamicDataVO()
                .setId((Long) data.get("id"))
                .setMainData(filteredData)
                .setFormName(formMetadata.getFormName())
                .setMainTableName(formMetadata.getMainTableName())
                .setCreateBy((Long) data.get("create_by"))
                .setCreateTime(createTime != null ? createTime.toLocalDateTime() : null)
                .setUpdateBy((Long) data.get("update_by"))
                .setUpdateTime((updateTime != null ? updateTime.toLocalDateTime() : null))
                .setProcessId(Objects.nonNull(data.get("process_id")) ? (Long) data.get("process_id") : null)
                .setOldProcessRecord(Objects.nonNull(data.get("old_process_record")) ? data.get("old_process_record").toString() : null);
    }


    /**
     * 根据控件类型验证字段值
     */
    private String validateFieldValueByType(FormControlConfigDTO control, Object value) {
        String controlType = control.getControlType().getCode();
        
        try {
            switch (controlType.toLowerCase()) {
                case "single_text":
                    // 验证长度
                    String text = value.toString();
                    if (control.getFieldLength() != null && text.length() > control.getFieldLength()) {
                        return String.format("长度超过限制，最多%d个字符", control.getFieldLength());
                    }
                    break;
                    
                case "number":
                    // 验证数字格式
                    try {
                        if (value instanceof String) {
                            Double.parseDouble(value.toString());
                        } else if (!(value instanceof Number)) {
                            return "数值格式不正确";
                        }
                        
                        // 验证数字精度（如果有配置）
                        if (control.getNumberConfig() != null) {
                            FormControlConfigDTO.NumberConfigDTO numberConfig = control.getNumberConfig();
                            double doubleValue = Double.parseDouble(value.toString());
                            
                            if (numberConfig.getMinValue() != null && doubleValue < numberConfig.getMinValue()) {
                                return String.format("数值不能小于%s", numberConfig.getMinValue());
                            }
                            
                            if (numberConfig.getMaxValue() != null && doubleValue > numberConfig.getMaxValue()) {
                                return String.format("数值不能大于%s", numberConfig.getMaxValue());
                            }
                        }
                    } catch (NumberFormatException e) {
                        return "数值格式不正确";
                    }
                    break;
                    
                case "phone":
                    // 验证手机号格式
                    String phone = value.toString();
                    if (!phone.matches("^[1][3-9][0-9]{9}$")) {
                        return "手机号格式不正确";
                    }
                    break;
                    
                case "date":
                    // 验证日期格式
                    if (!(value instanceof java.util.Date) && 
                        !(value instanceof java.time.LocalDate) && 
                        !(value instanceof java.time.LocalDateTime)) {
                        
                        String dateStr = value.toString();
                        if (!StringUtils.hasText(dateStr)) {
                            return "日期格式不正确";
                        }
                        
                        // 简单的日期格式验证
                        if (!dateStr.matches("\\d{4}-\\d{2}-\\d{2}.*")) {
                            return "日期格式不正确，请使用yyyy-MM-dd格式";
                        }
                    }
                    break;
                    
                case "radio":
                    // 验证单选选项
                    if (!CollectionUtils.isEmpty(control.getOptions())) {
                        String radioValue = value.toString();
                        boolean validOption = control.getOptions().stream()
                                .anyMatch(option -> option.getValue().equals(radioValue));
                        if (!validOption) {
                            return "选项值不在有效范围内";
                        }
                    }
                    break;
                    
                case "checkbox":
                    // 验证多选选项
                    if (!CollectionUtils.isEmpty(control.getOptions()) && value instanceof String) {
                        String checkboxValue = value.toString();
                        // 假设多选值以逗号分隔
                        String[] selectedValues = checkboxValue.split(",");
                        for (String selectedValue : selectedValues) {
                            boolean validOption = control.getOptions().stream()
                                    .anyMatch(option -> option.getValue().equals(selectedValue.trim()));
                            if (!validOption) {
                                return "选项值不在有效范围内: " + selectedValue.trim();
                            }
                        }
                    }
                    break;
                    
                case "department_multi":
                case "contact_person_multi":
                    // 验证多选ID格式
                    if (value instanceof String) {
                        String jsonStr = value.toString();
                        try {
                            @SuppressWarnings("unchecked")
                            List<Long> ids = objectMapper.readValue(jsonStr, List.class);
                            for (Object id : ids) {
                                if (id == null || !(id instanceof Number) || ((Number) id).longValue() <= 0) {
                                    return "ID格式不正确，必须为正整数";
                                }
                            }
                        } catch (Exception e) {
                            return "多选数据格式不正确，应为JSON数组";
                        }
                    }
                    break;
                    
                case "image":
                case "attachment":
                    // 验证文件URL格式
                    if (value instanceof String) {
                        String jsonStr = value.toString();
                        try {
                            @SuppressWarnings("unchecked")
                            List<String> urls = objectMapper.readValue(jsonStr, List.class);
                            for (String url : urls) {
                                if (!StringUtils.hasText(url)) {
                                    return "文件URL不能为空";
                                }
                                // 可以添加更多URL格式验证
                            }
                            
                            // 验证文件数量限制
                            if (control.getFileConfig() != null && control.getFileConfig().getMaxFileCount() != null) {
                                if (urls.size() > control.getFileConfig().getMaxFileCount()) {
                                    return String.format("文件数量超过限制，最多%d个", control.getFileConfig().getMaxFileCount());
                                }
                            }
                        } catch (Exception e) {
                            return "文件数据格式不正确，应为JSON数组";
                        }
                    }
                    break;
                    
                case "table":
                    // 验证表格数据格式
                    if (value instanceof String) {
                        String jsonStr = value.toString();
                        try {
                            @SuppressWarnings("unchecked")
                            List<Map<String, Object>> tableData = objectMapper.readValue(jsonStr, List.class);
                            
                            // 表格配置现在在子表配置中，这里只做基本格式验证
                            log.debug("表格数据基本格式验证通过，行数: {}", tableData.size());
                            
                        } catch (Exception e) {
                            return "表格数据格式不正确，应为JSON数组";
                        }
                    }
                    break;
                    
                default:
                    // 其他类型的基本验证
                    if (value instanceof String) {
                        String stringValue = (String) value;
                        if (stringValue.length() > 10000) {
                            return "数据长度过长";
                        }
                    }
                    break;
            }
            
        } catch (Exception e) {
            log.warn("字段验证异常: controlType={}, value={}, error={}", controlType, value, e.getMessage());
            return "数据格式验证异常";
        }
        
        return null; // 验证通过
    }

    /**
     * 处理数据默认值并过滤已删除字段
     * 
     * @param originalData 原始数据
     * @param formConfig 表单配置
     * @param isMainTable 是否为主表数据
     * @return 处理后的数据
     */
    private Map<String, Object> processDataWithDefaults(Map<String, Object> originalData, 
                                                        DynamicFormConfigDTO formConfig, 
                                                        boolean isMainTable) {
        if (originalData == null) {
            originalData = new HashMap<>();
        }
        
        Map<String, Object> processedData = new HashMap<>(originalData);
        
        // 获取相关的字段配置（排除已删除的字段）
        List<com.sf.form.model.dto.FormControlConfigDTO> relevantControls;
        if (isMainTable) {
            // 主表：排除表格类型控件
            relevantControls = formConfig.getControlConfigs().stream()
                    .filter(control -> !FormControlType.TABLE.equals(control.getControlType()))
                    .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))  // 过滤已删除的字段
                    .collect(Collectors.toList());
        } else {
            // 子表：通过表格控件的tableConfig.controls获取
            relevantControls = formConfig.getControlConfigs().stream()
                    .filter(control -> !FormControlType.TABLE.equals(control.getControlType()))
                    .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))  // 过滤已删除的字段
                    .flatMap(control -> control.getTableConfig().getControls().stream())  // 获取表格内的控件
                    .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))  // 过滤已删除的字段
                    .collect(Collectors.toList());
        }
        
        // 为每个字段处理默认值
/*        for (com.sf.form.model.dto.FormControlConfigDTO control : relevantControls) {
            String fieldName = control.getFieldName();
            
            // 如果字段值为空且有默认值，则设置默认值
            if (!processedData.containsKey(fieldName) || processedData.get(fieldName) == null || 
                (processedData.get(fieldName) instanceof String && !StringUtils.hasText((String) processedData.get(fieldName)))) {
                
                if (StringUtils.hasText(control.getDefaultValue())) {
                    processedData.put(fieldName, control.getDefaultValue());
                    log.debug("为字段 {} 设置默认值: {}", fieldName, control.getDefaultValue());
                }
            }
        }*/
        
        // 移除已删除字段的数据
        Set<String> validFieldNames = relevantControls.stream()
                .map(com.sf.form.model.dto.FormControlConfigDTO::getFieldName)
                .collect(Collectors.toSet());
        
        processedData.entrySet().removeIf(entry -> !validFieldNames.contains(entry.getKey()));
        
        return processedData;
    }

    /**
     * 处理子表数据的默认值
     * 只处理未被逻辑删除的子表数据
     */
    private Map<String, List<Map<String, Object>>> processSubDataWithDefaults(
            Map<String, List<Map<String, Object>>> originalSubData, DynamicFormConfigDTO formConfig) {
        
        if (CollectionUtils.isEmpty(originalSubData)) {
            return originalSubData;
        }
        
        // 先过滤出未被逻辑删除的表格控件（表格=子表）
        Set<String> activeSubTableNames = formConfig.getControlConfigs().stream()
                .filter(control -> FormControlType.TABLE.equals(control.getControlType()))
                .filter(control -> control.getTableConfig() != null)  // 表格类型控件
                .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))  // 过滤已删除的字段
                .map(control -> control.getTableConfig().getTableName())  // 使用配置的表名
                .collect(Collectors.toSet());
        
        Map<String, List<Map<String, Object>>> processedSubData = new HashMap<>();
        
        for (Map.Entry<String, List<Map<String, Object>>> entry : originalSubData.entrySet()) {
            String subTableName = entry.getKey();
            List<Map<String, Object>> subDataList = entry.getValue();
            
            // 只处理未被逻辑删除的子表
            if (!activeSubTableNames.contains(subTableName)) {
                log.debug("跳过已删除子表的数据处理: {}", subTableName);
                continue;
            }
            
            List<Map<String, Object>> processedList = new ArrayList<>();
            
            for (Map<String, Object> subDataRow : subDataList) {
                // 获取子表相关的字段配置（排除已删除的字段）
                // 通过表格控件的tableConfig.controls获取子表字段配置
                List<com.sf.form.model.dto.FormControlConfigDTO> subTableControls = formConfig.getControlConfigs().stream()
                        .filter(control -> FormControlType.TABLE.equals(control.getControlType()))
                        .filter(control -> control.getTableConfig() != null)  // 表格类型控件
                        .filter(control -> subTableName.equals(control.getTableConfig().getTableName()))  // 使用表名匹配
                        .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))  // 过滤已删除的字段
                        .flatMap(control -> control.getTableConfig().getControls().stream())  // 获取表格内的控件
                        .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))  // 过滤已删除的字段
                        .collect(Collectors.toList());
                
                Map<String, Object> processedRow = new HashMap<>(subDataRow);
                
                // 为子表行数据处理默认值
               /* for (com.sf.form.model.dto.FormControlConfigDTO control : subTableControls) {
                    String fieldName = control.getFieldName();
                    
                    if (!processedRow.containsKey(fieldName) || processedRow.get(fieldName) == null || 
                        (processedRow.get(fieldName) instanceof String && !StringUtils.hasText((String) processedRow.get(fieldName)))) {
                        
                        if (StringUtils.hasText(control.getDefaultValue())) {
                            processedRow.put(fieldName, control.getDefaultValue());
                            log.debug("为子表 {} 字段 {} 设置默认值: {}", subTableName, fieldName, control.getDefaultValue());
                        }
                    }
                }*/
                
                // 移除已删除字段的数据
                Set<String> validFieldNames = subTableControls.stream()
                        .map(com.sf.form.model.dto.FormControlConfigDTO::getFieldName)
                        .collect(Collectors.toSet());
                
                processedRow.entrySet().removeIf(e -> !validFieldNames.contains(e.getKey()));
                
                processedList.add(processedRow);
            }
            
            processedSubData.put(subTableName, processedList);
        }
        
        return processedSubData;
    }

    /**
     * 过滤已删除字段的数据
     * 
     * @param originalData 原始数据
     * @param formConfig 表单配置
     * @param isMainTable 是否为主表
     * @return 过滤后的数据
     */
    public Map<String, Object> filterDeletedFieldData(Map<String, Object> originalData,
                                                       DynamicFormConfigDTO formConfig, 
                                                       boolean isMainTable) {
        if (originalData == null) {
            return new HashMap<>();
        }

        Map<String, Object> filteredData = new HashMap<>(originalData);

        // 获取未删除的字段名集合
        Set<String> validFieldNames;
        if (isMainTable) {
            // 主表：排除表格类型控件
            validFieldNames = formConfig.getControlConfigs().stream()
                    .filter(control -> !FormControlType.TABLE.equals(control.getControlType()))
                    .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))  // 排除已删除字段
                    .map(com.sf.form.model.dto.FormControlConfigDTO::getFieldName)
                    .collect(Collectors.toSet());
        } else {
            // 子表：通过表格控件的tableConfig.controls获取
            validFieldNames = formConfig.getControlConfigs().stream()
                    .filter(control -> FormControlType.TABLE.equals(control.getControlType()))
                    .filter(control -> control.getTableConfig() != null)  // 表格类型控件
                    .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))  // 过滤已删除的字段
                    .flatMap(control -> control.getTableConfig().getControls().stream())  // 获取表格内的控件
                    .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))  // 过滤已删除的字段
                    .map(com.sf.form.model.dto.FormControlConfigDTO::getFieldName)
                    .collect(Collectors.toSet());
        }

        // 保留系统字段
        validFieldNames.add("id");
        validFieldNames.add("user_id");
        validFieldNames.add("create_by");
        validFieldNames.add("create_time");
        validFieldNames.add("update_by");
        validFieldNames.add("update_time");
        validFieldNames.add("del_flag");
        validFieldNames.add("main_id"); // 子表的主表关联字段
        validFieldNames.add("process_id"); // 发起流程id
        validFieldNames.add("data_source"); // 数据来源
        validFieldNames.add("old_process_record"); // 旧流程审批记录

        // 移除已删除字段的数据
        filteredData.entrySet().removeIf(entry -> !validFieldNames.contains(entry.getKey()));

        // formConfig.getControlConfigs()转成字段名->字段类型的Map
        Map<String, FormControlType> fieldControlTypeMap;
        if (isMainTable) {
            // 主表：排除表格类型控件
            fieldControlTypeMap = formConfig.getControlConfigs().stream()
                    .filter(control -> control.getTableConfig() == null)  // 排除表格类型控件
                    .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))  // 排除已删除字段
                    .collect(Collectors.toMap(FormControlConfigDTO::getFieldName, FormControlConfigDTO::getControlType));
        } else {
            // 子表：通过表格控件的tableConfig.controls获取
            fieldControlTypeMap = formConfig.getControlConfigs().stream()
                    .filter(control -> control.getTableConfig() != null)  // 表格类型控件
                    .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))  // 过滤已删除的字段
                    .flatMap(control -> control.getTableConfig().getControls().stream())  // 获取表格内的控件
                    .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))  // 过滤已删除的字段
                    .collect(Collectors.toMap(FormControlConfigDTO::getFieldName, FormControlConfigDTO::getControlType));
        }
        if(!CollectionUtils.isEmpty(fieldControlTypeMap)){
            // 遍历
            filteredData.forEach((fieldName, fieldValue) -> {
                FormControlType controlType = fieldControlTypeMap.get(fieldName);
                if(controlType != null){
                    filteredData.put(fieldName, FormControlType.objConvertToFront(controlType, fieldValue));
                }
            });
        }
        return filteredData;
    }

    /**
     * 过滤子表数据中已删除字段的数据
     */
    public Map<String, List<Map<String, Object>>> filterDeletedFieldSubData(
            Map<String, List<Map<String, Object>>> originalSubData, 
            DynamicFormConfigDTO formConfig) {
        
        if (CollectionUtils.isEmpty(originalSubData)) {
            return originalSubData;
        }

        Map<String, List<Map<String, Object>>> filteredSubData = new HashMap<>();

        for (Map.Entry<String, List<Map<String, Object>>> entry : originalSubData.entrySet()) {
            String subTableName = entry.getKey();
            List<Map<String, Object>> subDataList = entry.getValue();

            if (CollectionUtils.isEmpty(subDataList)) {
                filteredSubData.put(subTableName, subDataList);
                continue;
            }

            // 获取该子表未删除的字段名集合
            // 通过表格控件的tableConfig.controls获取子表字段配置
            Set<String> validFieldNames = formConfig.getControlConfigs().stream()
                    .filter(control -> FormControlType.TABLE.equals(control.getControlType()))
                    .filter(control -> control.getTableConfig() != null)  // 表格类型控件
                    .filter(control -> subTableName.equals(control.getTableConfig().getTableName()))  // 使用表名匹配
                    .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))  // 过滤已删除的字段
                    .flatMap(control -> control.getTableConfig().getControls().stream())  // 获取表格内的控件
                    .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))  // 过滤已删除的字段
                    .map(com.sf.form.model.dto.FormControlConfigDTO::getFieldName)
                    .collect(Collectors.toSet());

            // 保留系统字段
            validFieldNames.add("id");
            validFieldNames.add("main_id");
            validFieldNames.add("user_id");
            validFieldNames.add("create_by");
            validFieldNames.add("create_time");
            validFieldNames.add("update_by");
            validFieldNames.add("update_time");
            validFieldNames.add("del_flag");

            // formConfig.getControlConfigs()转成字段名->字段类型的Map
            // 通过表格控件的tableConfig.controls获取子表字段配置
            Map<String, FormControlType> fieldControlTypeMap = formConfig.getControlConfigs().stream()
                    .filter(control -> FormControlType.TABLE.equals(control.getControlType()))
                    .filter(control -> control.getTableConfig() != null)  // 表格类型控件
                    .filter(control -> subTableName.equals(control.getTableConfig().getTableName()))  // 使用表名匹配
                    .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))  // 过滤已删除的字段
                    .flatMap(control -> control.getTableConfig().getControls().stream())  // 获取表格内的控件
                    .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))  // 过滤已删除的字段
                    .collect(Collectors.toMap(FormControlConfigDTO::getFieldName, FormControlConfigDTO::getControlType));

            List<Map<String, Object>> filteredList = new ArrayList<>();
            
            for (Map<String, Object> subDataRow : subDataList) {
                Map<String, Object> filteredRow = new HashMap<>(subDataRow);
                filteredRow.entrySet().removeIf(e -> !validFieldNames.contains(e.getKey()));
                if(!CollectionUtils.isEmpty(fieldControlTypeMap)){
                    // 遍历
                    filteredRow.forEach((fieldName, fieldValue) -> {
                        FormControlType controlType = fieldControlTypeMap.get(fieldName);
                        if(controlType != null){
                            filteredRow.put(fieldName, FormControlType.objConvertToFront(controlType, fieldValue));
                        }
                    });
                }
                filteredList.add(filteredRow);
            }

            filteredSubData.put(subTableName, filteredList);
        }

        return filteredSubData;
    }

    /**
     * 启动审批流程
     * 
     * @param formId 表单ID
     * @param dataId 数据ID
     * @param insertDTO 插入数据DTO
     * @param formMetadata 表单元数据
     */
    private void startApprovalProcess(Long formId, Long dataId, DynamicDataInsertDTO insertDTO, DynamicFormMetadata formMetadata, DynamicFormConfigDTO formConfig, ProcessConfigInfo processConfig, Map<Long, UserBasicInfoVo> userBasicInfoVoMap
                                        , Map<String, Object> processedMainData, Map<String, List<Map<String, Object>>> processedSubData) {
        log.info("开始启动审批流程: formId={}, dataId={}", formId, dataId);
        try {
            // 2. 构建refInfo
            String refInfo = buildRefInfo(formMetadata, dataId, insertDTO, processedMainData, processedSubData);
            BWaveProcessSubmitDTO submitDTO = new BWaveProcessSubmitDTO();
            submitDTO.setSystemId(formMetadata.getSystemId());
            submitDTO.setBusType(ProcessBusTypeEnum.LOW_CODE_BUSINESS);
            submitDTO.setBusId(formId);
            submitDTO.setRefId(dataId);
            String title = insertDTO.getOperatorName() + "发起了" + formMetadata.getFormName() + "申请";
            submitDTO.setTitle(title);
            submitDTO.setRefInfo(refInfo);
            submitDTO.setCardData(buildCardDataInfo(title, insertDTO.getMainData(), formMetadata, formConfig, userBasicInfoVoMap));
            submitDTO.setProcessNodeConfigList(insertDTO.getProcessNodeConfigList());
            submitDTO.setOperatorId(insertDTO.getOperatorId());
            // 自定义流程id，用于被远程调用，也用于数据插入生成自定义流程id
            submitDTO.setCustomProcessId(insertDTO.getCustomProcessId());
            submitDTO.setProcessConfig(processConfig);
            waveProcessService.submitProcess(submitDTO);
        } catch (Exception e) {
            log.error("启动审批流程失败: formId={}, dataId={}", formId, dataId, e);
            throw new InvalidParamException("启动审批流程失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 构建审批记录的引用信息
     * 
     * @param formMetadata 表单元数据
     * @param dataId 数据ID
     * @param insertDTO 插入数据DTO
     * @return refInfo JSON字符串
     */
    private String buildRefInfo(DynamicFormMetadata formMetadata, Long dataId, DynamicDataInsertDTO insertDTO, Map<String, Object> processedMainData, Map<String, List<Map<String, Object>>> processedSubData) {
        try {
            Map<String, Object> refInfo = new HashMap<>();
            refInfo.put("formMetadata", formMetadata);
            refInfo.put("mainData", processedMainData);
            refInfo.put("subDataList", processedSubData);
            refInfo.put("dataId", dataId);
            return objectMapper.writeValueAsString(refInfo);
        } catch (Exception e) {
            log.error("构建refInfo失败", e);
            return "{}";
        }
    }

    /**
     * 构建卡片数据信息
     * 基于ProcessCardMessageService的buildProcessCardInfoMap方法构建基础卡片数据
     */
    private String buildCardDataInfo(String title, Map<String, Object> mainData, DynamicFormMetadata formMetadata, DynamicFormConfigDTO formConfig, Map<Long, UserBasicInfoVo> userBasicInfoVoMap) {
        try {
            List<CustomCardDataDTO> customCardDataDTOS = new ArrayList<>();
            customCardDataDTOS.addFirst(CustomCardDataDTO.makeDTO("icon_file", "主题", title));
            // 基础信息
            List<FormControlConfigDTO> controlConfigs = formConfig.getControlConfigs();
            // 根据sortOrder获取前三个字段名
            List<FormControlConfigDTO> formControlConfigDTOList = controlConfigs.stream()
                    .filter(formControlConfigDTO -> ( Boolean.FALSE.equals(formControlConfigDTO.getDeleted())
                            && !FormControlType.TABLE.equals(formControlConfigDTO.getControlType())
                            && !FormControlType.CUSTOM_TABLE.equals(formControlConfigDTO.getControlType())
                            && !FormControlType.IMAGE.equals(formControlConfigDTO.getControlType())
                            && !FormControlType.ATTACHMENT.equals(formControlConfigDTO.getControlType())
                            && !FormControlType.DEPARTMENT.equals(formControlConfigDTO.getControlType())
                            && !FormControlType.DEPARTMENT_MULTI.equals(formControlConfigDTO.getControlType())
                    )).toList();
            for (FormControlConfigDTO formControlConfigDTO : formControlConfigDTOList) {
                // 如果是标题
                if(FormControlType.TITLE.equals(formControlConfigDTO.getControlType())){
                    customCardDataDTOS.add(CustomCardDataDTO.makeDTO("icon_signal", formControlConfigDTO.getLabel(), formControlConfigDTO.getTitleConfig().getTitle()));
                } else if(FormControlType.RADIO.equals(formControlConfigDTO.getControlType()) || FormControlType.DROPDOWN_SINGLE.equals(formControlConfigDTO.getControlType())){
                    if(Objects.isNull(mainData.get(formControlConfigDTO.getFieldName()))){
                        continue;
                    }
                    if(WaveFormOptionSourceTypeEnum.REMOTE.equals(formControlConfigDTO.getOptionSourceType())){
                        continue;
                    }
                    List<FormControlConfigDTO.OptionDTO> options = formControlConfigDTO.getOptions();
                    if(CollectionUtil.isEmpty(options)){
                        continue;
                    }
                    for (FormControlConfigDTO.OptionDTO option : options) {
                        if(option.getValue().equals(mainData.get(formControlConfigDTO.getFieldName()))){
                            customCardDataDTOS.add(CustomCardDataDTO.makeDTO("icon_signal", formControlConfigDTO.getLabel(), option.getLabel()));
                            break;
                        }
                    }
                } else if(FormControlType.CHECKBOX.equals(formControlConfigDTO.getControlType()) || FormControlType.DROPDOWN_MULTI.equals(formControlConfigDTO.getControlType())) {
                    if(WaveFormOptionSourceTypeEnum.REMOTE.equals(formControlConfigDTO.getOptionSourceType())){
                        continue;
                    }
                    List<FormControlConfigDTO.OptionDTO> options = formControlConfigDTO.getOptions();
                    if(CollectionUtil.isEmpty(options)){
                        continue;
                    }
                    // 选中的option的label需要用逗号隔开
                    Object checkboxObj = mainData.get(formControlConfigDTO.getFieldName());
                    if(Objects.isNull(checkboxObj)) {
                        continue;
                    }
                    // json转成String 数组
                    List<String> checkboxList = JacksonUtil.jsonToList(checkboxObj.toString(), String.class);
                    String checkboxLabel = options.stream()
                            .filter(option -> checkboxList.contains(option.getValue()))
                            .map(FormControlConfigDTO.OptionDTO::getLabel)
                            .collect(Collectors.joining(","));
                    customCardDataDTOS.add(CustomCardDataDTO.makeDTO("icon_signal", formControlConfigDTO.getLabel(), checkboxLabel));
                } else if(FormControlType.CONTACT_PERSON.equals(formControlConfigDTO.getControlType())) {
                    if(Objects.isNull(mainData.get(formControlConfigDTO.getFieldName()))){
                        continue;
                    }
                    // 从userBasicInfoVoMap获取名称
                    UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(Long.parseLong(mainData.get(formControlConfigDTO.getFieldName()).toString()));
                    customCardDataDTOS.add(CustomCardDataDTO.makeDTO("icon_signal", formControlConfigDTO.getLabel(), userBasicInfoVo.getNickname()));
                } else if(FormControlType.CONTACT_PERSON_MULTI.equals(formControlConfigDTO.getControlType())) {
                    if(Objects.isNull(mainData.get(formControlConfigDTO.getFieldName()))){
                        continue;
                    }
                     Object multiPersonObj = mainData.get(formControlConfigDTO.getFieldName());
                     List<Long> multiPersonList = JacksonUtil.jsonToList(multiPersonObj.toString(), Long.class);
                     String multiPersonLabel = multiPersonList.stream()
                            .map(personId -> userBasicInfoVoMap.get(personId))
                             .filter(Objects::nonNull)
                             .map(UserBasicInfoVo::getNickname)
                            .collect(Collectors.joining(","));
                     customCardDataDTOS.add(CustomCardDataDTO.makeDTO("icon_signal", formControlConfigDTO.getLabel(), multiPersonLabel));
                } else {
                    // 中文名称+值，获取使用字段名获取
                    customCardDataDTOS.add(CustomCardDataDTO.makeDTO("icon_signal", formControlConfigDTO.getLabel(), String.valueOf(mainData.get(formControlConfigDTO.getFieldName()))));
                }
                // 主题+可以解析的前五条
                if(customCardDataDTOS.size() >= 6 ){
                    break;
                }
            }
            return JacksonUtil.toJsonString(customCardDataDTOS);
        } catch (Exception e) {
            log.error("构建卡片数据信息失败", e);
            throw new InvalidParamException("构建卡片数据信息失败");
        }
    }

    /**
     * 获取所有表单的编辑权限属性Map
     * @param currentNodeId 当前配置的节点ID
     * @param processJson
     * @return
     */
    private Map<String, ProcessFormPropertiesEditPermTypeEnum> allFormEditPermPropertiesMap(String currentNodeId, String processJson){
        DingTalkProcessNodeDTO dingTalkProcessNodeDTO = dingTalkProcessNodeValidator.parseProcessJson(processJson);
        Map<String, ProcessFormPropertiesEditPermTypeEnum> allFormEditPermPropertiesMap =
                dingTalkProcessNodeDTO.findAllFormEditPermPropertiesMap(currentNodeId);
        return Optional.ofNullable(allFormEditPermPropertiesMap).orElse(new HashMap<>());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> importData(Long formId, org.springframework.web.multipart.MultipartFile file, Long operatorId) {
        log.info("开始导入表单数据: formId={}", formId);
        
        try {
            // 1. 获取表单配置
            DynamicFormMetadata formMetadata = dynamicFormMetadataService.getById(formId);
            if (formMetadata == null) {
                throw new InvalidParamException("表单不存在: " + formId);
            }
            
            DynamicFormConfigDTO formConfig = parseFormConfig(formMetadata.getFormConfig());
            
            // 2. 读取Excel文件
            cn.hutool.poi.excel.ExcelReader reader = cn.hutool.poi.excel.ExcelUtil.getReader(file.getInputStream());
            List<Map<String, Object>> excelData = reader.readAll();
            reader.close();
            
            if (CollectionUtils.isEmpty(excelData)) {
                throw new InvalidParamException("Excel文件中没有数据");
            }
            
            // 3. 获取用户信息映射（用于反向查找用户ID）
            Map<Long, UserBasicInfoVo> userBasicInfoMap = new HashMap<>();
            Map<String, Long> userNameToIdMap = new HashMap<>();
            CommonResponse<Map<Long, UserBasicInfoVo>> userMapResponse = spaceFusionBasicFeignService.userBasicMap();
            if (userMapResponse.isStatus() && userMapResponse.getInfo() != null) {
                userBasicInfoMap = userMapResponse.getInfo();
                // 构建姓名到ID的映射
                for (Map.Entry<Long, UserBasicInfoVo> entry : userBasicInfoMap.entrySet()) {
                    userNameToIdMap.put(entry.getValue().getNickname(), entry.getKey());
                }
            }
            
            // 4. 解析Excel数据为表单数据
            List<DynamicDataInsertDTO> insertDTOList = parseExcelToFormData(
                excelData, formConfig, userNameToIdMap);
            
            // 5. 批量插入数据
            int successCount = 0;
            int failCount = 0;
            List<String> errorMessages = new ArrayList<>();
            
            for (int i = 0; i < insertDTOList.size(); i++) {
                try {
                    DynamicDataInsertDTO insertDTO = insertDTOList.get(i);
                    insertDTO.setOperatorId(operatorId);
                    insertData(formId, insertDTO);
                    successCount++;
                } catch (Exception e) {
                    failCount++;
                    errorMessages.add(String.format("第%d条数据导入失败: %s", i + 1, e.getMessage()));
                    log.error("导入第{}条数据失败", i + 1, e);
                }
            }
            
            Map<String, Object> result = new HashMap<>();
            result.put("totalCount", insertDTOList.size());
            result.put("successCount", successCount);
            result.put("failCount", failCount);
            result.put("errorMessages", errorMessages);
            
            log.info("表单数据导入完成: formId={}, 成功={}, 失败={}", formId, successCount, failCount);
            return result;
            
        } catch (Exception e) {
            log.error("导入表单数据失败: formId={}", formId, e);
            throw new InvalidParamException("导入数据失败: " + e.getMessage());
        }
    }

    @Override
    public Map<String, Object> exportTemplate(Long formId) {
        log.info("开始导出表单导入模板: formId={}", formId);
        
        try {
            // 1. 获取表单配置
            DynamicFormMetadata formMetadata = dynamicFormMetadataService.getById(formId);
            if (formMetadata == null) {
                throw new InvalidParamException("表单不存在: " + formId);
            }
            
            DynamicFormConfigDTO formConfig = parseFormConfig(formMetadata.getFormConfig());
            
            // 2. 构建Excel表头（仅包含主表字段，过滤子表、附件、图片字段）
            List<String> headers = buildTemplateHeaders(formConfig);
            
            // 3. 构建返回结果
            Map<String, Object> result = new HashMap<>();
            result.put("headers", headers);
            result.put("formName", formMetadata.getFormName());
            result.put("data", new ArrayList<>()); // 模板不包含数据行，只有表头
            
            log.info("表单导入模板导出成功: formId={}, 表头数量={}", formId, headers.size());
            return result;
            
        } catch (Exception e) {
            log.error("导出表单导入模板失败: formId={}", formId, e);
            throw new InvalidParamException("导出模板失败: " + e.getMessage());
        }
    }
    
    /**
     * 构建模板表头（用于导入模板）
     * 不包含：子表字段、附件字段、图片字段、发起人、审批状态
     */
    private List<String> buildTemplateHeaders(DynamicFormConfigDTO formConfig) {
        List<String> headers = new ArrayList<>();
        
        // 1. 序号
//        headers.add("序号");
        
        // 2. 主表字段（过滤TABLE、CUSTOM_TABLE、ATTACHMENT、IMAGE类型）
        List<FormControlConfigDTO> mainControls = formConfig.getControlConfigs().stream()
                .filter(control -> !FormControlType.TABLE.equals(control.getControlType()))
                .filter(control -> !FormControlType.CUSTOM_TABLE.equals(control.getControlType()))
                .filter(control -> !FormControlType.ATTACHMENT.equals(control.getControlType()))
                .filter(control -> !FormControlType.IMAGE.equals(control.getControlType()))
                .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))
                .sorted((c1, c2) -> {
                    Integer order1 = c1.getSortOrder() != null ? c1.getSortOrder() : 0;
                    Integer order2 = c2.getSortOrder() != null ? c2.getSortOrder() : 0;
                    return order1.compareTo(order2);
                })
                .collect(Collectors.toList());
        
        for (FormControlConfigDTO control : mainControls) {
            headers.add(control.getLabel());
        }
        
        return headers;
    }

    /**
     * 解析Excel数据为表单数据
     * 注意：不支持子表数据导入，不支持附件和图片字段导入
     */
    private List<DynamicDataInsertDTO> parseExcelToFormData(
            List<Map<String, Object>> excelData,
            DynamicFormConfigDTO formConfig,
            Map<String, Long> userNameToIdMap) {
        
        List<DynamicDataInsertDTO> result = new ArrayList<>();
        
        // 获取主表控件配置（排除TABLE、CUSTOM_TABLE、ATTACHMENT、IMAGE类型）
        List<FormControlConfigDTO> mainControls = formConfig.getControlConfigs().stream()
                .filter(control -> !FormControlType.TABLE.equals(control.getControlType()))
                .filter(control -> !FormControlType.CUSTOM_TABLE.equals(control.getControlType()))
                .filter(control -> !FormControlType.ATTACHMENT.equals(control.getControlType()))
                .filter(control -> !FormControlType.IMAGE.equals(control.getControlType()))
                .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))
                .collect(Collectors.toList());
        
        // 构建label到控件的映射
        Map<String, FormControlConfigDTO> labelToMainControlMap = mainControls.stream()
                .collect(Collectors.toMap(FormControlConfigDTO::getLabel, c -> c, (c1, c2) -> c1));
        
        for (Map<String, Object> excelRow : excelData) {
            // 跳过序号列
            excelRow.remove("序号");
            
            // 解析主表数据
            Map<String, Object> mainData = new LinkedHashMap<>();
            boolean hasMainData = false;
            
            for (Map.Entry<String, Object> entry : excelRow.entrySet()) {
                String label = entry.getKey();
                Object value = entry.getValue();
                
                // 跳过发起人和审批状态（这些是系统字段）
                if ("发起人".equals(label) || "审批状态".equals(label)) {
                    continue;
                }
                
                // 特殊处理：审批记录字段映射到系统字段 old_process_record
                if ("审批记录".equals(label)) {
                    if (value != null && !"".equals(value.toString().trim())) {
                        mainData.put("old_process_record", value.toString());
                        hasMainData = true;
                    }
                    continue;
                }
                
                // 主表字段（不再处理子表字段）
                if (labelToMainControlMap.containsKey(label)) {
                    FormControlConfigDTO control = labelToMainControlMap.get(label);
                    Object parsedValue = parseImportValue(control, value, userNameToIdMap);
                    mainData.put(control.getFieldName(), parsedValue);
                    
                    // 判断是否有非空主表数据
                    if (parsedValue != null && !"".equals(parsedValue)) {
                        hasMainData = true;
                    }
                }
            }
            
            // 如果有主表数据，创建新的DTO（每行Excel数据对应一条记录，不再支持子表）
            if (hasMainData) {
                DynamicDataInsertDTO dto = new DynamicDataInsertDTO();
                dto.setMainData(mainData);
                dto.setSubDataList(new HashMap<>()); // 不导入子表数据
                result.add(dto);
            }
        }
        
        return result;
    }

    /**
     * 解析导入的值
     * 根据控件类型将Excel中的文本值转换为数据库存储格式
     */
    private Object parseImportValue(FormControlConfigDTO control, Object value,
                                    Map<String, Long> userNameToIdMap) {
        if (value == null || "".equals(value.toString().trim())) {
            return null;
        }
        
        String strValue = value.toString().trim();
        FormControlType controlType = control.getControlType();
        
        try {
            switch (controlType) {
                case RADIO:
                case DROPDOWN_SINGLE:
                    // 单选：将label转换为value
                    if (!CollectionUtils.isEmpty(control.getOptions())) {
                        for (FormControlConfigDTO.OptionDTO option : control.getOptions()) {
                            if (option.getLabel().equals(strValue)) {
                                return option.getValue();
                            }
                        }
                    }
                    return strValue;
                    
                case CHECKBOX:
                case DROPDOWN_MULTI:
                    // 多选：将逗号分隔的label转换为value数组
                    if (!CollectionUtils.isEmpty(control.getOptions())) {
                        String[] labels = strValue.split("[,，]");
                        List<String> values = new ArrayList<>();
                        for (String label : labels) {
                            label = label.trim();
                            for (FormControlConfigDTO.OptionDTO option : control.getOptions()) {
                                if (option.getLabel().equals(label)) {
                                    values.add(option.getValue());
                                    break;
                                }
                            }
                        }
                        return values;
                    }
                    return strValue;
                    
                case CONTACT_PERSON:
                    // 联系人单选：将姓名转换为用户ID
                    if (userNameToIdMap.containsKey(strValue)) {
                        return userNameToIdMap.get(strValue);
                    }
                    return null;
                    
                case CONTACT_PERSON_MULTI:
                    // 联系人多选：将逗号分隔的姓名转换为用户ID数组
                    String[] names = strValue.split("[,，]");
                    List<Long> userIds = new ArrayList<>();
                    for (String name : names) {
                        name = name.trim();
                        if (userNameToIdMap.containsKey(name)) {
                            userIds.add(userNameToIdMap.get(name));
                        }
                    }
                    return userIds;
                    
                case NUMBER:
                    // 数字：转换为数值类型
                    try {
                        if (strValue.contains(".")) {
                            return Double.parseDouble(strValue);
                        } else {
                            return Long.parseLong(strValue);
                        }
                    } catch (NumberFormatException e) {
                        log.warn("数字格式错误: {}", strValue);
                        return null;
                    }
                    
                case DATE:
                    // 日期：保持字符串格式或转换为时间戳
                    return strValue;
                    
                case DATE_RANGE:
                    // 日期区间：解析为数组
                    if (strValue.contains("至")) {
                        String[] dates = strValue.split("至");
                        List<String> dateList = new ArrayList<>();
                        for (String date : dates) {
                            dateList.add(date.trim());
                        }
                        return dateList;
                    }
                    return strValue;
                    
                case IMAGE:
                case ATTACHMENT:
                    // 图片/附件：解析为URL数组
                    String[] urls = strValue.split("[,，]");
                    List<String> urlList = new ArrayList<>();
                    for (String url : urls) {
                        url = url.trim();
                        if (!url.isEmpty()) {
                            urlList.add(url);
                        }
                    }
                    return urlList;
                    
                default:
                    // 其他类型：直接返回字符串
                    return strValue;
            }
        } catch (Exception e) {
            log.error("解析导入值失败: controlType={}, value={}", controlType, value, e);
            return strValue;
        }
    }

    @Override
    public Map<String, Object> parseImportData(Long formId, org.springframework.web.multipart.MultipartFile file) {
        log.info("开始解析导入Excel数据: formId={}", formId);
        
        try {
            // 1. 获取表单配置
            DynamicFormMetadata formMetadata = dynamicFormMetadataService.getById(formId);
            if (formMetadata == null) {
                throw new InvalidParamException("表单不存在: " + formId);
            }
            
            DynamicFormConfigDTO formConfig = parseFormConfig(formMetadata.getFormConfig());
            
            // 2. 读取Excel文件（按行列读取，避免重复列名被覆盖）
            cn.hutool.poi.excel.ExcelReader reader = cn.hutool.poi.excel.ExcelUtil.getReader(file.getInputStream());
            
            // 读取表头（第一行）
            List<Object> headerRow = reader.readRow(0);
            if (CollectionUtils.isEmpty(headerRow)) {
                reader.close();
                throw new InvalidParamException("Excel文件表头为空");
            }
            
            // 读取数据行数
            int rowCount = reader.getRowCount();
            if (rowCount <= 1) {
                reader.close();
                throw new InvalidParamException("Excel文件中没有数据");
            }
            
            // 只取第一条数据（第二行，索引为1）
            if (rowCount > 2) {
                log.info("Excel中有{}条数据，仅解析第一条", rowCount - 1);
            }
            List<Object> dataRow = reader.readRow(1);
            reader.close();
            
            if (CollectionUtils.isEmpty(dataRow)) {
                throw new InvalidParamException("Excel第一条数据为空");
            }
            
            // 3. 获取用户信息映射（用于反向查找用户ID）
            Map<String, Long> userNameToIdMap = new HashMap<>();
            CommonResponse<Map<Long, UserBasicInfoVo>> userMapResponse = spaceFusionBasicFeignService.userBasicMap();
            if (userMapResponse.isStatus() && userMapResponse.getInfo() != null) {
                Map<Long, UserBasicInfoVo> userBasicInfoMap = userMapResponse.getInfo();
                // 构建姓名到ID的映射
                for (Map.Entry<Long, UserBasicInfoVo> entry : userBasicInfoMap.entrySet()) {
                    userNameToIdMap.put(entry.getValue().getNickname(), entry.getKey());
                }
            }
            
            // 4. 获取主表控件配置（排除表格类型控件），保持JSON配置中的顺序
            List<FormControlConfigDTO> mainControls = formConfig.getControlConfigs().stream()
                    .filter(c -> c.getTableConfig() == null)  // 排除表格类型控件
                    .filter(c -> !Boolean.TRUE.equals(c.getDeleted()))  // 过滤已删除的字段
                    .collect(Collectors.toList());
            
            // 创建label到控件列表的映射（支持同名label）
            Map<String, List<FormControlConfigDTO>> labelToControlsMap = new LinkedHashMap<>();
            for (FormControlConfigDTO control : mainControls) {
                String label = control.getLabel();
                labelToControlsMap.computeIfAbsent(label, k -> new ArrayList<>()).add(control);
            }
            
            // 5. 按列索引匹配表头和数据
            Map<String, Object> mainData = new LinkedHashMap<>();
            
            // 用于跟踪每个label已经使用了多少次（处理重名情况）
            Map<String, Integer> labelUsageCount = new HashMap<>();
            
            // 遍历所有列
            for (int colIndex = 0; colIndex < headerRow.size(); colIndex++) {
                Object headerObj = headerRow.get(colIndex);
                if (headerObj == null) {
                    continue;
                }
                
                String label = headerObj.toString().trim();
                
                // 跳过序号列
                if ("序号".equals(label)) {
                    continue;
                }
                
                // 跳过系统字段
                if ("发起人".equals(label) || "审批状态".equals(label)) {
                    continue;
                }
                
                // 获取对应列的数据值
                Object value = colIndex < dataRow.size() ? dataRow.get(colIndex) : null;
                
                // 特殊处理：审批记录字段映射到系统字段 old_process_record
                if ("审批记录".equals(label)) {
                    if (value != null && !"".equals(value.toString().trim())) {
                        mainData.put("old_process_record", value.toString());
                    }
                    continue;
                }
                
                // 主表字段
                if (labelToControlsMap.containsKey(label)) {
                    // 获取该label对应的所有控件列表
                    List<FormControlConfigDTO> controlsWithSameLabel = labelToControlsMap.get(label);
                    
                    // 获取当前label已经使用的次数
                    int usageCount = labelUsageCount.getOrDefault(label, 0);
                    
                    // 如果超出控件数量，记录警告并跳过
                    if (usageCount >= controlsWithSameLabel.size()) {
                        log.warn("Excel中label={}的列数({})超过了表单配置中的控件数量({})", 
                                label, usageCount + 1, controlsWithSameLabel.size());
                        continue;
                    }
                    
                    // 按顺序取对应的控件
                    FormControlConfigDTO control = controlsWithSameLabel.get(usageCount);
                    
                    // 更新使用次数
                    labelUsageCount.put(label, usageCount + 1);
                    
                    // 跳过不需要转换的类型：附件、图片、自定义表格
                    FormControlType controlType = control.getControlType();
                    if (controlType == FormControlType.ATTACHMENT || 
                        controlType == FormControlType.IMAGE || 
                        controlType == FormControlType.CUSTOM_TABLE) {
                        log.debug("跳过控件类型: {} - {}", control.getFieldName(), controlType);
                        continue;
                    }
                    
                    // 解析值
                    Object parsedValue = parseImportValue(control, value, userNameToIdMap);
                    // 使用fieldName作为key（这是前端控件的key）
                    mainData.put(control.getFieldName(), parsedValue);
                }
            }
            
            log.info("Excel数据解析完成: formId={}, 主表字段数={}", formId, mainData.size());
            return mainData;
            
        } catch (Exception e) {
            log.error("解析导入Excel数据失败: formId={}", formId, e);
            throw new InvalidParamException("解析数据失败: " + e.getMessage());
        }
    }
} 