package com.sf.form.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.SystemCodeEnum;
import com.sf.core.model.vo.system.SystemApiVo;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.model.vo.wave.SfWaveResourceInitiatorPermissionVo;
import com.sf.core.model.vo.wave.SfWaveResourceVo;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.sf.form.dao.mapper.DynamicDataMapper;
import com.sf.form.dao.mapper.DynamicFormMetadataMapper;
import com.sf.form.model.dto.DynamicFormConfigDTO;
import com.sf.form.model.dto.DynamicFormInitiatorPermissionsDTO;
import com.sf.form.model.dto.FormControlConfigDTO;
import com.sf.form.model.dto.SimpleGetFormInfoListDTO;
import com.sf.form.model.entity.DynamicFormMetadata;
import com.sf.form.model.enums.DynamicFormInitiatorPermissionType;
import com.sf.form.model.enums.FormControlType;
import com.sf.form.model.enums.FormStatusEnum;
import com.sf.form.model.vo.DynamicFormMetadataListVO;
import com.sf.form.model.vo.DynamicFormMetadataVO;
import com.sf.form.model.vo.SimpleDynamicFormMetadataVO;
import com.sf.form.service.IDynamicFormMetadataService;
import com.sf.form.service.IDynamicTableService;
import com.sf.form.service.IBDynamicFormInitiatorPermissionsService;
import com.sf.form.service.IBDynamicFormAdminPermissionsService;
import com.sf.form.model.entity.BDynamicFormInitiatorPermissions;
import com.sf.form.model.entity.BDynamicFormAdminPermissions;
import com.sf.form.service.feign.SpaceFusionBasicFeignService;
import com.sf.form.utils.FieldNameGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 动态表单元数据Service实现类
 * 实现动态表单元数据的具体业务逻辑
 *
 * @author CodeWave
 * @since 2024-01-01
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DynamicFormMetadataServiceImpl extends ServiceImpl<DynamicFormMetadataMapper, DynamicFormMetadata> 
        implements IDynamicFormMetadataService {

    private final DynamicFormMetadataMapper dynamicFormMetadataMapper;
    private final DynamicDataMapper dynamicDataMapper;
    private final ObjectMapper objectMapper;
    private final IDynamicTableService dynamicTableService;
    private final FieldNameGenerator fieldNameGenerator;
    private final IBDynamicFormInitiatorPermissionsService initiatorPermissionsService;
    private final IBDynamicFormAdminPermissionsService adminPermissionsService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DynamicFormMetadataVO createDynamicForm(DynamicFormConfigDTO configDTO) {
        log.info("开始创建动态表单: {}", configDTO.getFormName());

        configDTO.validateCreate();

        // 1. 验证表单名称唯一性
        if (checkFormNameExists(configDTO.getFormName(), null)) {
            throw new InvalidParamException("表单名称已存在: " + configDTO.getFormName());
        }

        CommonResponse<SystemApiVo> systemApiVoCommonResponse = spaceFusionBasicFeignService.platformAppConfig(null, configDTO.getSystemId());
        SystemApiVo systemApiVo = systemApiVoCommonResponse.getInfo();
        // 判断code是否存在于枚举
        SystemCodeEnum systemCodeEnum = SystemCodeEnum.getEnumByCode(systemApiVo.getSysCode());
        if (Objects.isNull(systemCodeEnum)) {
            throw new InvalidParamException("当前应用系统code未存在于枚举，请联系管理员！");
        }

        // 2. 生成唯一的主表名称
        String mainTableName = generateUniqueMainTableName();

        // 3. 为所有控件自动生成字段名（如果没有字段名或字段名为空）
        processFieldNames(configDTO);

        // 4. 生成子表名称JSON数组
        String subTableNamesJson = generateSubTableNamesJson(configDTO);

        // 自校验table和子表的table是否生成了
        validTableAndSubTableNameGenerate(configDTO, mainTableName);

        // 5. 转换配置为JSON
        String formConfigJson;
        try {
            formConfigJson = objectMapper.writeValueAsString(configDTO);
        } catch (JsonProcessingException e) {
            log.error("表单配置JSON序列化失败", e);
            throw new InvalidParamException("表单配置格式错误");
        }


        // 6. 创建表单元数据
        DynamicFormMetadata metadata = new DynamicFormMetadata()
                .setFormName(configDTO.getFormName())
                .setFormDescription(configDTO.getFormDescription())
                .setFormStatus(configDTO.getFormStatus() != null ? configDTO.getFormStatus() : FormStatusEnum.DRAFT)
                .setFormConfig(formConfigJson)
                .setMainTableName(mainTableName)
                .setSubTableNames(subTableNamesJson)
                .setGroupId(configDTO.getGroupId())
                .setCreateBy(SpaceFusionStpUtil.getLoginId())
                .setCreateTime(LocalDateTime.now())
                .setSystemId(configDTO.getSystemId());

        if(CollectionUtil.isNotEmpty(configDTO.getInitiatorPermissionList())){
            metadata.setInitPermissionInfo(JacksonUtil.toJsonString(configDTO.getInitiatorPermissionList()));
        } else {
            metadata.setInitPermissionInfo(JacksonUtil.toJsonString(new ArrayList<>()));
        }

        if(CollectionUtil.isNotEmpty(configDTO.getAdminPermissionList())){
            metadata.setAdminPermissionInfo(JacksonUtil.toJsonString(configDTO.getAdminPermissionList()));
        } else {
            metadata.setAdminPermissionInfo(JacksonUtil.toJsonString(new ArrayList<>()));
        }

        boolean saved = save(metadata);
        if (!saved) {
            throw new InvalidParamException("保存表单元数据失败");
        }

        // 7. 保存权限配置
        saveFormPermissions(metadata.getId(), configDTO);

        // 8. 创建数据库表
        try {
            dynamicTableService.createTable(mainTableName, configDTO);
            log.info("成功创建动态表: {}", mainTableName);
        } catch (Exception e) {
            // 手动回滚的根本原因是 DDL 操作无法参与事务管理，一旦 DDL 执行成功就无法回滚。
            // 为了保证业务数据的一致性，必须在 DDL 操作失败时手动清理已保存的元数据和权限配置。
            // 这是数据库 DDL 操作本身的限制，不是 Spring 事务管理的问题。
            log.error("创建动态表失败: {}", mainTableName, e);
            
            // 回滚权限配置
            rollbackFormPermissions(metadata.getId());
            
            // 回滚数据，删除已保存的元数据
            removeById(metadata.getId());
            throw new InvalidParamException("创建数据库表失败: " + e.getMessage());
        }

        DynamicFormMetadataVO dynamicFormMetadataVO = convertToVO(metadata);

        // 放在最后，异步5秒后刷新菜单数据方法
        if(FormStatusEnum.RELEASED.equals(configDTO.getFormStatus())) {
            refreshMenuDelay(configDTO.getInitiatorPermissionList());
        }

        return dynamicFormMetadataVO;
    }


    private void refreshMenuDelay(List<DynamicFormInitiatorPermissionsDTO> dynamicFormInitiatorPermissionsList){
        // 使用示例
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            try {
                Thread.sleep(2000); // 只会阻塞当前虚拟线程
                refreshMenu(dynamicFormInitiatorPermissionsList);
                // 其他任务不受影响继续执行
            } catch (InterruptedException e) {
                log.error("菜单刷新任务延迟中被中断", e);
                Thread.currentThread().interrupt();
            }
        });
    }

    private void refreshMenu(List<DynamicFormInitiatorPermissionsDTO> dynamicFormInitiatorPermissionsList) {
        if(CollectionUtil.isNotEmpty(dynamicFormInitiatorPermissionsList)) {
            boolean anyMatchAll = dynamicFormInitiatorPermissionsList.stream().anyMatch(sfWaveResourceInitiatorPermissionVo -> DynamicFormInitiatorPermissionType.ALL.equals(sfWaveResourceInitiatorPermissionVo.getPermissionType()));
            if(anyMatchAll){
                // 所有处理，然后return
                CommonResponse<Map<Long, UserBasicInfoVo>> userBasicMapResp = spaceFusionBasicFeignService.userBasicMap();
                Map<Long, UserBasicInfoVo> userBasicMap = userBasicMapResp.getInfo();
                // userBasicMap获取所有key就是userId转成List
                List<Long> userIdList = userBasicMap.values().stream().map(UserBasicInfoVo::getId).toList();
                spaceFusionBasicFeignService.refreshUserMenuPermission(userIdList);
                return;
            }

            // 如果没有指定所有，则去看有没有指定成员
            // anyMatchSpecific
            boolean anyMatchSpecific = dynamicFormInitiatorPermissionsList.stream().anyMatch(sfWaveResourceInitiatorPermissionVo -> DynamicFormInitiatorPermissionType.SPECIFIC.equals(sfWaveResourceInitiatorPermissionVo.getPermissionType()));
            if(anyMatchSpecific){
                // 获取所有userId
                List<Long> userIdList = new ArrayList<>();
                List<Long> specificUserIdList = dynamicFormInitiatorPermissionsList.stream().filter(sfWaveResourceInitiatorPermissionVo -> DynamicFormInitiatorPermissionType.SPECIFIC.equals(sfWaveResourceInitiatorPermissionVo.getPermissionType())).map(DynamicFormInitiatorPermissionsDTO::getUserId).filter(Objects::nonNull).toList();
                if(CollectionUtil.isNotEmpty(specificUserIdList)){
                    userIdList.addAll(specificUserIdList);
                }
                // 获取所有deptIdList
                List<Long> deptIdList = dynamicFormInitiatorPermissionsList.stream().filter(sfWaveResourceInitiatorPermissionVo -> DynamicFormInitiatorPermissionType.SPECIFIC.equals(sfWaveResourceInitiatorPermissionVo.getPermissionType())).map(DynamicFormInitiatorPermissionsDTO::getDeptId).filter(Objects::nonNull).toList();
                if(CollectionUtil.isNotEmpty(deptIdList)){
                    CommonResponse<Map<Long, List<UserBasicInfoVo>>> deptIdEmployeesInfoResp= spaceFusionBasicFeignService.getDeptIdEmployeesInfo(deptIdList);
                    if(deptIdEmployeesInfoResp.isStatus()){
                        List<UserBasicInfoVo> userBasicInfoVos = deptIdEmployeesInfoResp.getInfo().values().stream().flatMap(List::stream).toList();
                        if(CollectionUtil.isNotEmpty(userBasicInfoVos)){
                            userIdList.addAll(userBasicInfoVos.stream().map(UserBasicInfoVo::getId).toList());
                        }
                    } else {
                        log.error("获取部门员工信息失败: {} msg:{}", deptIdList, deptIdEmployeesInfoResp.getMsg());
                    }
                }
                // 最后刷新
                if(CollectionUtil.isNotEmpty(userIdList)){
                    spaceFusionBasicFeignService.refreshUserMenuPermission(userIdList);
                }
            }
        }
    }

    private void validTableAndSubTableNameGenerate(DynamicFormConfigDTO configDTO, String mainTableName) {
        if (StrUtil.isBlank(mainTableName)) {
            throw new InvalidParamException("主表设计名称生成失败！！");
        }
        for (FormControlConfigDTO control : configDTO.getControlConfigs()) {
            if (control.getControlType() == FormControlType.TABLE) {
                if (StrUtil.isBlank(control.getTableConfig().getTableName())) {
                    throw new InvalidParamException("子表设计名称生成失败！！");
                }
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DynamicFormMetadataVO updateDynamicForm(Long id, DynamicFormConfigDTO configDTO) {
        log.info("开始更新动态表单: {}, ID: {}", configDTO.getFormName(), id);

        configDTO.validateUpdate();

        // 1. 查询现有表单
        DynamicFormMetadata existingMetadata = this.lambdaQuery().eq(DynamicFormMetadata::getId, id).eq(DynamicFormMetadata::getDelFlag, 0).one();
        if (existingMetadata == null) {
            throw new InvalidParamException("表单不存在: " + id);
        }

        // 原状态
        FormStatusEnum originFormStatus = existingMetadata.getFormStatus();

        // 2. 验证表单名称唯一性（排除自己）
        if (checkFormNameExists(configDTO.getFormName(), id)) {
            throw new InvalidParamException("表单名称已存在: " + configDTO.getFormName());
        }

        CommonResponse<SystemApiVo> systemApiVoCommonResponse = spaceFusionBasicFeignService.platformAppConfig(null, configDTO.getSystemId());
        SystemApiVo systemApiVo = systemApiVoCommonResponse.getInfo();
        // 判断code是否存在于枚举
        SystemCodeEnum systemCodeEnum = SystemCodeEnum.getEnumByCode(systemApiVo.getSysCode());
        if (Objects.isNull(systemCodeEnum)) {
            throw new InvalidParamException("当前应用系统code未存在于枚举，请联系管理员！");
        }

        // 3. 为所有控件自动生成字段名（如果没有字段名或字段名为空）
        processFieldNames(configDTO);

        // 4. 生成子表名称JSON数组
        String subTableNamesJson = generateSubTableNamesJson(configDTO);

        // 自校验table和子表的table是否生成了
        validTableAndSubTableNameGenerate(configDTO, existingMetadata.getMainTableName());

        // 3. 转换配置为JSON
        String formConfigJson;
        try {
            formConfigJson = objectMapper.writeValueAsString(configDTO);
        } catch (JsonProcessingException e) {
            log.error("表单配置JSON序列化失败", e);
            throw new InvalidParamException("表单配置格式错误");
        }

        // 5. 解析旧配置用于表结构对比
        DynamicFormConfigDTO oldConfigDTO;
        try {
            oldConfigDTO = objectMapper.readValue(existingMetadata.getFormConfig(), DynamicFormConfigDTO.class);
        } catch (JsonProcessingException e) {
            log.error("解析旧表单配置失败", e);
            throw new InvalidParamException("旧表单配置格式错误");
        }

        // 6. 处理逻辑删除的控件
        processLogicalDeletion(oldConfigDTO, configDTO);

        // 7. 更新表单元数据
        existingMetadata.setFormName(configDTO.getFormName())
                .setFormDescription(configDTO.getFormDescription())
                .setFormStatus(configDTO.getFormStatus())
                .setFormConfig(formConfigJson)
                .setSubTableNames(subTableNamesJson)
                .setGroupId(configDTO.getGroupId())
                .setUpdateBy(SpaceFusionStpUtil.getLoginId())
                .setUpdateTime(LocalDateTime.now())
                .setSystemId(configDTO.getSystemId());

        if(CollectionUtil.isNotEmpty(configDTO.getInitiatorPermissionList())){
            existingMetadata.setInitPermissionInfo(JacksonUtil.toJsonString(configDTO.getInitiatorPermissionList()));
        } else {
            existingMetadata.setInitPermissionInfo(JacksonUtil.toJsonString(new ArrayList<>()));
        }

        if(CollectionUtil.isNotEmpty(configDTO.getAdminPermissionList())){
            existingMetadata.setAdminPermissionInfo(JacksonUtil.toJsonString(configDTO.getAdminPermissionList()));
        } else {
            existingMetadata.setAdminPermissionInfo(JacksonUtil.toJsonString(new ArrayList<>()));
        }

        boolean updated = updateById(existingMetadata);
        if (!updated) {
            throw new InvalidParamException("更新表单元数据失败");
        }

        // 8. 更新权限配置
        updateFormPermissions(id, configDTO);

        // 9. 同步表结构更新
        try {
            dynamicTableService.syncTableStructure(existingMetadata.getMainTableName(), oldConfigDTO, configDTO);
            log.info("表单元数据和表结构更新成功: formId={}, tableName={}", id, existingMetadata.getMainTableName());
        } catch (Exception e) {
            log.error("表结构同步失败，回滚元数据和权限配置更新: formId={}", id, e);
            
            // 手动回滚的根本原因是 DDL 操作无法参与事务管理，一旦 DDL 执行成功就无法回滚。
            // 为了保证业务数据的一致性，必须在 DDL 操作失败时手动清理已保存的元数据和权限配置。
            // 这是数据库 DDL 操作本身的限制，不是 Spring 事务管理的问题。
            
            // 回滚权限配置到原始状态
            rollbackFormPermissionsToOriginal(id, oldConfigDTO);
            
            // 回滚元数据更新，恢复原始配置
            try {
                existingMetadata.setFormName(oldConfigDTO.getFormName())
                        .setFormDescription(oldConfigDTO.getFormDescription())
                        .setFormStatus(oldConfigDTO.getFormStatus())
                        .setFormConfig(objectMapper.writeValueAsString(oldConfigDTO));
                updateById(existingMetadata);
            } catch (JsonProcessingException jsonEx) {
                log.error("回滚配置时JSON序列化失败", jsonEx);
            }
            throw new InvalidParamException("表结构同步失败: " + e.getMessage());
        }

        DynamicFormMetadataVO dynamicFormMetadataVO = convertToVO(existingMetadata);

        if(!originFormStatus.equals(configDTO.getFormStatus()) && (FormStatusEnum.RELEASED.equals(configDTO.getFormStatus()) || FormStatusEnum.DISABLED.equals(configDTO.getFormStatus()))) {
            // 放在最后，异步5秒后刷新菜单数据方法
            refreshMenuDelay(configDTO.getInitiatorPermissionList());
        }

        return dynamicFormMetadataVO;
    }

    @Override
    public IPage<DynamicFormMetadataListVO> queryFormMetadataPage(Integer pageNum, Integer pageSize, Long systemId,
                                                              String formName, Integer formStatus) {
        log.debug("分页查询表单元数据: pageNum={}, pageSize={}, formName={}, formStatus={}", 
                  pageNum, pageSize, formName, formStatus);

        Page<DynamicFormMetadataListVO> page = new Page<>(pageNum, pageSize);
        IPage<DynamicFormMetadataListVO> resultPage = dynamicFormMetadataMapper.selectFormMetadataPage(page, systemId, formName, formStatus);

        // 转换为VO
        IPage<DynamicFormMetadataListVO> voPage = new Page<>(resultPage.getCurrent(), resultPage.getSize(), resultPage.getTotal());
        voPage.setRecords(resultPage.getRecords().stream()
                .map(this::convertListVO)
                .collect(Collectors.toList()));

        return voPage;
    }

    @Override
    public DynamicFormMetadataVO getFormMetadataById(Long id) {
        DynamicFormMetadata metadata = getById(id);
        if (metadata == null) {
            throw new InvalidParamException("表单不存在: " + id);
        }
        return convertToVO(metadata);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteDynamicForm(Long id) {
        log.info("开始删除动态表单: {}", id);

        DynamicFormMetadata metadata = getById(id);
        if (metadata == null) {
            throw new InvalidParamException("表单不存在: " + id);
        }

        // 1. 先删除相关数据（包括主表和子表数据）
        try {
            deleteFormData(id, metadata);
        } catch (Exception e) {
            log.warn("删除表单数据失败: formId={}, 原因: {}", id, e.getMessage());
            // 数据删除失败不影响表结构删除，但需要记录
        }

/*        // 2. 物理删除数据库表（包括子表）
        try {
            // 解析表单配置，获取子表信息
            DynamicFormConfigDTO formConfig = parseFormConfig(metadata.getFormConfig());
            
            // 删除子表
            if (!CollectionUtils.isEmpty(formConfig.getSubTableConfigs())) {
                for (DynamicFormConfigDTO.SubTableConfigDTO subTableConfig : formConfig.getSubTableConfigs()) {
                    try {
                        String dropSql = "DROP TABLE IF EXISTS " + subTableConfig.getSubTableName() + " CASCADE";
                        dynamicTableService.executeDDL(dropSql);
                        log.info("成功删除子表: {}", subTableConfig.getSubTableName());
                    } catch (Exception e) {
                        log.warn("删除子表失败: {}, 原因: {}", subTableConfig.getSubTableName(), e.getMessage());
                        String remark = String.format("删除子表失败: %s", subTableConfig.getSubTableName());
                        throw new InvalidParamException(remark);
                    }
                }
            }
            // 删除主表
            String dropMainTableSql = "DROP TABLE IF EXISTS " + metadata.getMainTableName() + " CASCADE";
            dynamicTableService.executeDDL(dropMainTableSql);
            log.info("成功删除动态表及子表: {}", metadata.getMainTableName());
        } catch (Exception e) {
            log.warn("删除动态表失败: {}, 原因: {}", metadata.getMainTableName(), e.getMessage());
            // 表删除失败不影响元数据删除结果，只记录警告日志
            String remark = String.format("删除动态表失败: %s", metadata.getMainTableName());
            throw new InvalidParamException(remark);
        }*/

        // 3. 逻辑删除表单元数据
        boolean deleted = removeById(id);
        if (!deleted) {
            throw new InvalidParamException("删除表单元数据失败");
        }

        return true;
    }

    /**
     * 删除表单相关的所有数据
     */
    private void deleteFormData(Long formId, DynamicFormMetadata metadata) {
        try {
            log.info("开始清理表单数据: formId={}, mainTable={}", formId, metadata.getMainTableName());
            
            // 解析表单配置
            DynamicFormConfigDTO formConfig = parseFormConfig(metadata.getFormConfig());
            
            // 删除子表数据（使用动态SQL逻辑删除）
            // 现在从表格控件配置中获取子表信息
            if (!CollectionUtils.isEmpty(formConfig.getControlConfigs())) {
                for (FormControlConfigDTO control : formConfig.getControlConfigs()) {
                    if ("TABLE".equals(control.getControlType().getCode()) && 
                        control.getTableConfig() != null && 
                        !control.getDeleted()) {
                        String subTableName = control.getTableConfig().getTableName();
                        try {
                            String deleteSql = String.format(
                                "UPDATE %s SET del_flag = 1, update_time = CURRENT_TIMESTAMP WHERE del_flag = 0",
                                subTableName);
                            int deletedCount = dynamicDataMapper.updateData(deleteSql);
                            log.info("逻辑删除子表数据: subTable={}, deletedCount={}", subTableName, deletedCount);
                        } catch (Exception e) {
                            log.error("删除子表数据失败: subTable={}", subTableName, e);
                        }
                    }
                }
            }
            
            // 删除主表数据（使用动态SQL逻辑删除）
            try {
                String deleteSql = String.format(
                    "UPDATE %s SET del_flag = 1, update_time = CURRENT_TIMESTAMP WHERE del_flag = 0",
                    metadata.getMainTableName());
                int deletedCount = dynamicDataMapper.updateData(deleteSql);
                log.info("逻辑删除主表数据: mainTable={}, deletedCount={}", metadata.getMainTableName(), deletedCount);
            } catch (Exception e) {
                log.error("删除主表数据失败: mainTable={}", metadata.getMainTableName(), e);
            }
            
        } catch (Exception e) {
            log.error("清理表单数据失败: formId={}", formId, e);
            throw e;
        }
    }

    /**
     * 解析表单配置JSON
     */
    private DynamicFormConfigDTO parseFormConfig(String formConfigJson) {
        try {
            return objectMapper.readValue(formConfigJson, DynamicFormConfigDTO.class);
        } catch (JsonProcessingException e) {
            log.error("解析表单配置JSON失败", e);
            throw new InvalidParamException("表单配置格式错误: " + e.getMessage());
        }
    }

    /**
     * 过滤逻辑删除的控件
     * 包括主表控件和子表控件
     */
    private DynamicFormConfigDTO filterDeletedControls(DynamicFormConfigDTO configDTO) {
        if (configDTO == null || CollectionUtils.isEmpty(configDTO.getControlConfigs())) {
            return configDTO;
        }

        // 创建新的配置对象
        DynamicFormConfigDTO filteredConfig = new DynamicFormConfigDTO();
        BeanUtils.copyProperties(configDTO, filteredConfig);

        // 过滤主表控件
        List<FormControlConfigDTO> filteredControls = configDTO.getControlConfigs().stream()
                .filter(control -> !Boolean.TRUE.equals(control.getDeleted()))
                .map(this::filterSubTableControls)
                .collect(Collectors.toList());

        filteredConfig.setControlConfigs(filteredControls);
        return filteredConfig;
    }

    /**
     * 过滤子表控件中的逻辑删除控件
     */
    private FormControlConfigDTO filterSubTableControls(FormControlConfigDTO control) {
        // 如果不是表格控件或没有子表配置，直接返回
        if (!FormControlType.TABLE.equals(control.getControlType()) || 
            control.getTableConfig() == null || 
            CollectionUtils.isEmpty(control.getTableConfig().getControls())) {
            return control;
        }

        // 创建新的控件对象
        FormControlConfigDTO filteredControl = new FormControlConfigDTO();
        BeanUtils.copyProperties(control, filteredControl);

        // 过滤子表控件中的逻辑删除控件
        List<FormControlConfigDTO> filteredSubControls = control.getTableConfig().getControls().stream()
                .filter(subControl -> !Boolean.TRUE.equals(subControl.getDeleted()))
                .collect(Collectors.toList());

        // 创建新的表格配置
        FormControlConfigDTO.TableConfigDTO filteredTableConfig = new FormControlConfigDTO.TableConfigDTO();
        BeanUtils.copyProperties(control.getTableConfig(), filteredTableConfig);
        filteredTableConfig.setControls(filteredSubControls);

        filteredControl.setTableConfig(filteredTableConfig);
        return filteredControl;
    }

    /**
     * 处理逻辑删除的控件
     * 1. 将前端没有传过来的控件（但老数据里有的且不是逻辑删除的）进行逻辑删除
     * 2. 将之前被逻辑删除的字段追加到控件列表中
     */
    private void processLogicalDeletion(DynamicFormConfigDTO oldConfigDTO, DynamicFormConfigDTO newConfigDTO) {
        if (oldConfigDTO == null || newConfigDTO == null) {
            return;
        }

        // 处理主表控件
        processMainTableControlsLogicalDeletion(oldConfigDTO.getControlConfigs(), newConfigDTO.getControlConfigs());

        // 处理子表控件
        processSubTableControlsLogicalDeletion(oldConfigDTO.getControlConfigs(), newConfigDTO.getControlConfigs());
    }

    /**
     * 处理主表控件的逻辑删除
     */
    private void processMainTableControlsLogicalDeletion(List<FormControlConfigDTO> oldControls, 
                                                        List<FormControlConfigDTO> newControls) {
        if (CollectionUtils.isEmpty(oldControls) || CollectionUtils.isEmpty(newControls)) {
            return;
        }

        // 创建新控件字段名映射
        Map<String, FormControlConfigDTO> newControlMap = newControls.stream()
                .collect(Collectors.toMap(
                    control -> control.getFieldName() != null ? control.getFieldName() : "",
                    control -> control,
                    (existing, replacement) -> existing
                ));

        // 创建旧控件位置映射，用于保持原有顺序
        Map<String, Integer> oldControlPositionMap = new HashMap<>();
        for (int i = 0; i < oldControls.size(); i++) {
            FormControlConfigDTO control = oldControls.get(i);
            if (control.getFieldName() != null) {
                oldControlPositionMap.put(control.getFieldName(), i);
            }
        }

        // 处理旧控件
        for (FormControlConfigDTO oldControl : oldControls) {
            String fieldName = oldControl.getFieldName();
            if (fieldName == null) {
                continue;
            }

            FormControlConfigDTO newControl = newControlMap.get(fieldName);
            
            if (newControl == null) {
                // 前端没有传这个控件
                if (!Boolean.TRUE.equals(oldControl.getDeleted())) {
                    // 如果之前不是逻辑删除状态，现在需要逻辑删除
                    log.info("逻辑删除主表控件: {}", fieldName);
                    oldControl.setDeleted(true);
                    
                    // 按原位置插入逻辑删除的控件，保持原有顺序
                    insertControlAtOriginalPosition(newControls, oldControl, oldControlPositionMap, oldControls);
                } else {
                    // 如果之前已经是逻辑删除状态，直接追加到新数据中
                    log.info("追加已逻辑删除的主表控件: {}", fieldName);
                    insertControlAtOriginalPosition(newControls, oldControl, oldControlPositionMap, oldControls);
                }
            } else {
                // 前端传了这个控件，检查是否需要恢复逻辑删除状态
                if (Boolean.TRUE.equals(oldControl.getDeleted()) && !Boolean.TRUE.equals(newControl.getDeleted())) {
                    log.info("恢复主表控件: {}", fieldName);
                    newControl.setDeleted(false);
                }
            }
        }
    }

    /**
     * 按原位置插入控件，保持原有顺序
     */
    private void insertControlAtOriginalPosition(List<FormControlConfigDTO> newControls, 
                                               FormControlConfigDTO controlToInsert,
                                               Map<String, Integer> oldControlPositionMap,
                                               List<FormControlConfigDTO> oldControls) {
        String fieldName = controlToInsert.getFieldName();
        Integer originalPosition = oldControlPositionMap.get(fieldName);
        
        if (originalPosition == null) {
            // 如果找不到原位置，直接添加到末尾
            newControls.add(controlToInsert);
            return;
        }
        
        // 找到在新控件列表中应该插入的位置
        int insertIndex = 0;
        for (int i = 0; i < newControls.size(); i++) {
            FormControlConfigDTO existingControl = newControls.get(i);
            String existingFieldName = existingControl.getFieldName();
            
            if (existingFieldName != null) {
                Integer existingOriginalPosition = oldControlPositionMap.get(existingFieldName);
                if (existingOriginalPosition != null && existingOriginalPosition > originalPosition) {
                    insertIndex = i;
                    break;
                }
            }
            insertIndex = i + 1; // 如果当前控件在原位置之后，插入位置后移
        }
        
        // 在计算出的位置插入控件
        newControls.add(insertIndex, controlToInsert);
        log.debug("在位置 {} 插入逻辑删除的控件: {}", insertIndex, fieldName);
    }

    /**
     * 处理子表控件的逻辑删除
     */
    private void processSubTableControlsLogicalDeletion(List<FormControlConfigDTO> oldControls, 
                                                       List<FormControlConfigDTO> newControls) {
        if (CollectionUtils.isEmpty(oldControls) || CollectionUtils.isEmpty(newControls)) {
            return;
        }

        // 创建新表格控件映射
        Map<String, FormControlConfigDTO> newTableControlMap = newControls.stream()
                .filter(control -> FormControlType.TABLE.equals(control.getControlType()) && 
                                 control.getTableConfig() != null)
                .collect(Collectors.toMap(
                    control -> control.getTableConfig().getTableName(),
                    control -> control,
                    (existing, replacement) -> existing
                ));

        // 处理旧表格控件
        for (FormControlConfigDTO oldControl : oldControls) {
            if (!FormControlType.TABLE.equals(oldControl.getControlType()) || 
                oldControl.getTableConfig() == null ||
                CollectionUtils.isEmpty(oldControl.getTableConfig().getControls())) {
                continue;
            }

            String tableName = oldControl.getTableConfig().getTableName();
            FormControlConfigDTO newTableControl = newTableControlMap.get(tableName);

            if (newTableControl == null || 
                newTableControl.getTableConfig() == null ||
                CollectionUtils.isEmpty(newTableControl.getTableConfig().getControls())) {
                continue;
            }

            // 处理子表内的控件
            processSubTableInnerControlsLogicalDeletion(
                oldControl.getTableConfig().getControls(),
                newTableControl.getTableConfig().getControls()
            );
        }
    }

    /**
     * 处理子表内控件的逻辑删除
     */
    private void processSubTableInnerControlsLogicalDeletion(List<FormControlConfigDTO> oldSubControls, 
                                                            List<FormControlConfigDTO> newSubControls) {
        if (CollectionUtils.isEmpty(oldSubControls) || CollectionUtils.isEmpty(newSubControls)) {
            return;
        }

        // 创建新子表控件字段名映射
        Map<String, FormControlConfigDTO> newSubControlMap = newSubControls.stream()
                .collect(Collectors.toMap(
                    control -> control.getFieldName() != null ? control.getFieldName() : "",
                    control -> control,
                    (existing, replacement) -> existing
                ));

        // 创建旧子表控件位置映射，用于保持原有顺序
        Map<String, Integer> oldSubControlPositionMap = new HashMap<>();
        for (int i = 0; i < oldSubControls.size(); i++) {
            FormControlConfigDTO control = oldSubControls.get(i);
            if (control.getFieldName() != null) {
                oldSubControlPositionMap.put(control.getFieldName(), i);
            }
        }

        // 处理旧子表控件
        for (FormControlConfigDTO oldSubControl : oldSubControls) {
            String fieldName = oldSubControl.getFieldName();
            if (fieldName == null) {
                continue;
            }

            FormControlConfigDTO newSubControl = newSubControlMap.get(fieldName);
            
            if (newSubControl == null) {
                // 前端没有传这个子表控件
                if (!Boolean.TRUE.equals(oldSubControl.getDeleted())) {
                    // 如果之前不是逻辑删除状态，现在需要逻辑删除
                    log.info("逻辑删除子表控件: {}", fieldName);
                    oldSubControl.setDeleted(true);
                    
                    // 按原位置插入逻辑删除的子表控件，保持原有顺序
                    insertControlAtOriginalPosition(newSubControls, oldSubControl, oldSubControlPositionMap, oldSubControls);
                } else {
                    // 如果之前已经是逻辑删除状态，直接追加到新数据中
                    log.info("追加已逻辑删除的子表控件: {}", fieldName);
                    insertControlAtOriginalPosition(newSubControls, oldSubControl, oldSubControlPositionMap, oldSubControls);
                }
            } else {
                // 前端传了这个子表控件，检查是否需要恢复逻辑删除状态
                if (Boolean.TRUE.equals(oldSubControl.getDeleted()) && !Boolean.TRUE.equals(newSubControl.getDeleted())) {
                    log.info("恢复子表控件: {}", fieldName);
                    newSubControl.setDeleted(false);
                }
            }
        }
    }

    @Override
    public boolean publishForm(Long id) {
        return updateFormStatus(id, FormStatusEnum.RELEASED);
    }

    @Override
    public boolean disableForm(Long id) {
        return updateFormStatus(id, FormStatusEnum.DISABLED);
    }

    @Override
    public boolean checkFormNameExists(String formName, Long excludeId) {
        if (!StringUtils.hasText(formName)) {
            return false;
        }
        DynamicFormMetadata existing = dynamicFormMetadataMapper.selectByFormNameExcludeId(formName, excludeId);
        return existing != null;
    }

    @Override
    public String generateUniqueMainTableName() {
        String basePrefix = "dyn_form_";
        String suffix;
        String tableName;
        
        do {
            suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
            tableName = basePrefix + suffix;
        } while (dynamicFormMetadataMapper.selectByMainTableName(tableName) != null);
        
        return tableName;
    }

    public String generateUniqueSubTableName() {
        String basePrefix = "dyn_sub_";
        String suffix;
        String tableName;

        do {
            suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
            tableName = basePrefix + suffix;
        } while (dynamicFormMetadataMapper.checkSubTableNameExists(tableName) > 0);

        return tableName;
    }

    @Override
    public DynamicFormMetadataVO getFormByMainTableName(String mainTableName) {
        DynamicFormMetadata metadata = dynamicFormMetadataMapper.selectByMainTableName(mainTableName);
        if (metadata == null) {
            throw new InvalidParamException("主表名称对应的表单不存在: " + mainTableName);
        }
        return convertToVO(metadata);
    }

    @Override
    public Long countFormsByStatus(FormStatusEnum formStatus) {
        return dynamicFormMetadataMapper.countByFormStatus(formStatus);
    }


    /**
     * 更新表单状态
     */
    private boolean updateFormStatus(Long id, FormStatusEnum status) {
        DynamicFormMetadata metadata = getById(id);
        if (metadata == null) {
            throw new InvalidParamException("表单不存在: " + id);
        }
        List<BDynamicFormInitiatorPermissions> dynamicFormInitiatorPermissionsList = initiatorPermissionsService.lambdaQuery().eq(BDynamicFormInitiatorPermissions::getFormId, id).list();

        FormStatusEnum originFormStatus = metadata.getFormStatus();

        metadata.setFormStatus(status);

        boolean updated = updateById(metadata);
        if(updated){
            if(!originFormStatus.equals(status) && (FormStatusEnum.RELEASED.equals(status) || FormStatusEnum.DISABLED.equals(status))){
              // 放在最后，异步5秒后刷新菜单数据方法
                if(CollectionUtil.isNotEmpty(dynamicFormInitiatorPermissionsList)){
                    List<DynamicFormInitiatorPermissionsDTO> dynamicFormInitiatorPermissionsDTOS = dynamicFormInitiatorPermissionsList.stream().map(BDynamicFormInitiatorPermissions::convertToDTO).toList();
                    refreshMenuDelay(dynamicFormInitiatorPermissionsDTOS);
                }
            }
        }
        return updated;
    }

    /**
     * 处理控件字段名生成
     * 为没有字段名或字段名为空的控件自动生成唯一的字段名
     * 包括主表控件和表格控件内的表单控件
     */
    private void processFieldNames(DynamicFormConfigDTO configDTO) {
        if (CollectionUtils.isEmpty(configDTO.getControlConfigs())) {
            return;
        }

        // 验证表格嵌套：禁止表格控件内嵌套表格控件
        validateTableNesting(configDTO.getControlConfigs());

        // 收集已存在的字段名（包括被标记删除的，确保唯一性）
        java.util.Set<String> existingFieldNames = new java.util.HashSet<>();
        
        // 第一遍扫描：收集已有的字段名（包括主表控件和表格控件内的控件）
        collectExistingFieldNames(configDTO.getControlConfigs(), existingFieldNames);

        // 第二遍扫描：为空字段名生成新的字段名（包括主表控件和表格控件内的控件）
        generateMissingFieldNames(configDTO.getControlConfigs(), existingFieldNames);
    }

    /**
     * 验证表格嵌套：禁止表格控件内嵌套表格控件
     * 如果发现表格嵌套，抛出异常
     */
    private void validateTableNesting(List<FormControlConfigDTO> controls) {
        for (FormControlConfigDTO control : controls) {
            // 检查是否为表格控件
            if (FormControlType.TABLE.equals(control.getControlType()) && 
                control.getTableConfig() != null && 
                !CollectionUtils.isEmpty(control.getTableConfig().getControls())) {
                
                // 检查表格控件内是否包含其他表格控件
                for (FormControlConfigDTO subControl : control.getTableConfig().getControls()) {
                    if (FormControlType.TABLE.equals(subControl.getControlType())) {
                        String errorMsg = String.format("表格控件内不允许嵌套表格控件。表格控件 '%s' 内包含了表格控件 '%s'，请修改表单配置。", 
                                control.getLabel(), subControl.getLabel());
                        log.error(errorMsg);
                        throw new InvalidParamException(errorMsg);
                    }
                }
            }
        }
    }

    /**
     * 收集已存在的字段名
     * 包括主表控件和表格控件内的控件
     */
    private void collectExistingFieldNames(List<FormControlConfigDTO> controls, java.util.Set<String> existingFieldNames) {
        for (FormControlConfigDTO control : controls) {
            // 收集主表控件的字段名
            if (StringUtils.hasText(control.getFieldName())) {
                existingFieldNames.add(control.getFieldName().toLowerCase());
            }
            
            // 收集表格控件内控件的字段名
            if (control.getTableConfig() != null && !CollectionUtils.isEmpty(control.getTableConfig().getControls())) {
                for (FormControlConfigDTO subControl : control.getTableConfig().getControls()) {
                    if (StringUtils.hasText(subControl.getFieldName())) {
                        existingFieldNames.add(subControl.getFieldName().toLowerCase());
                    }
                }
            }
        }
    }

    /**
     * 为缺失的字段名生成新的字段名
     * 包括主表控件和表格控件内的控件
     * 注意：表格控件本身不生成字段名，只处理表格内的子表控件
     */
    private void generateMissingFieldNames(List<FormControlConfigDTO> controls, java.util.Set<String> existingFieldNames) {
        for (FormControlConfigDTO control : controls) {
            // 跳过表格控件本身的字段名生成
            if (FormControlType.TABLE.equals(control.getControlType())) {
                log.debug("跳过表格控件 {} 的字段名生成", control.getLabel());
            } else {
                // 为主表控件生成字段名（非表格控件）
                if (!StringUtils.hasText(control.getFieldName())) {
                    String newFieldName = fieldNameGenerator.generateFieldName(control.getControlType(), existingFieldNames);
                    control.setFieldName(newFieldName);
                    existingFieldNames.add(newFieldName.toLowerCase());
                    log.debug("为主表控件 {} 生成字段名: {}", control.getLabel(), newFieldName);
                }
            }
            
            // 为表格控件内的控件生成字段名
            if (control.getTableConfig() != null && !CollectionUtils.isEmpty(control.getTableConfig().getControls())) {
                for (FormControlConfigDTO subControl : control.getTableConfig().getControls()) {
                    if (!StringUtils.hasText(subControl.getFieldName())) {
                        String newFieldName = fieldNameGenerator.generateFieldName(subControl.getControlType(), existingFieldNames);
                        subControl.setFieldName(newFieldName);
                        existingFieldNames.add(newFieldName.toLowerCase());
                        log.debug("为表格控件 {} 内的表单控件 {} 生成字段名: {}", 
                                control.getLabel(), subControl.getLabel(), newFieldName);
                    }
                }
            }
        }
    }

    /**
     * 生成子表名称JSON数组
     * 现在从表格控件配置中提取子表信息
     */
    private String generateSubTableNamesJson(DynamicFormConfigDTO configDTO) {
        if (CollectionUtils.isEmpty(configDTO.getControlConfigs())) {
            return "[]";
        }

        try {
            java.util.List<String> subTableNames = new java.util.ArrayList<>();
            
            // 遍历所有控件，找到表格类型控件
            for (FormControlConfigDTO control : configDTO.getControlConfigs()) {
                if (FormControlType.TABLE.equals(control.getControlType()) &&
                    control.getTableConfig() != null && 
                    !control.getDeleted()) {
                    
                    // 如果还没有生成表名，则生成一个
                    if (!StringUtils.hasText(control.getTableConfig().getTableName())) {
                        String generatedTableName = generateUniqueSubTableName();
                        control.getTableConfig().setTableName(generatedTableName);
                        log.debug("为表格控件 {} 生成子表名称: {}", control.getLabel(), generatedTableName);
                    }
                    
                    subTableNames.add(control.getTableConfig().getTableName());
                }
            }

            return objectMapper.writeValueAsString(subTableNames);
        } catch (JsonProcessingException e) {
            log.error("子表名称JSON序列化失败", e);
            return "[]";
        }
    }

    /**
     * 转换为VO
     */
    private DynamicFormMetadataVO convertToVO(DynamicFormMetadata metadata) {
        DynamicFormMetadataVO vo = new DynamicFormMetadataVO();
        BeanUtils.copyProperties(metadata, vo);
        
        // 过滤逻辑删除的控件后返回给前端
        DynamicFormConfigDTO filteredConfig = filterDeletedControls(parseFormConfig(metadata.getFormConfig()));
        try {
            vo.setFormConfig(objectMapper.writeValueAsString(filteredConfig));
        } catch (JsonProcessingException e) {
            log.error("过滤后的表单配置JSON序列化失败", e);
            // 如果序列化失败，使用原始配置
        }
        
        return vo.setFormStatusWithText(metadata.getFormStatus());
    }

    /**
     * 转换为VO
     */
    private DynamicFormMetadataListVO convertListVO(DynamicFormMetadataListVO metadata) {

        // 过滤逻辑删除的控件后返回给前端
        DynamicFormConfigDTO filteredConfig = filterDeletedControls(parseFormConfig(metadata.getFormConfig()));
        try {
            metadata.setFormConfig(objectMapper.writeValueAsString(filteredConfig));
        } catch (JsonProcessingException e) {
            log.error("过滤后的表单配置JSON序列化失败", e);
            // 如果序列化失败，使用原始配置
        }

        return metadata.setFormStatusWithText(metadata.getFormStatus());
    }

    @Override
    public boolean checkSubTableNameExists(String subTableName) {
        if (!StringUtils.hasText(subTableName)) {
            return false;
        }
        Long count = dynamicFormMetadataMapper.checkSubTableNameExists(subTableName);
        return count != null && count > 0;
    }

    @Override
    public String generateNewSubTableName() {
        return generateUniqueSubTableName();
    }

    @Override
    public List<SfWaveResourceVo> findAllMenuResource() {
        return dynamicFormMetadataMapper.findAllMenuResource();
    }

    @Override
    public List<SfWaveResourceInitiatorPermissionVo> findAllMenuResourceInitPerm() {
        return dynamicFormMetadataMapper.findAllMenuResourceInitPerm();
    }

    @Override
    public List<SimpleDynamicFormMetadataVO> getFormInfoList(SimpleGetFormInfoListDTO dto) {
        if(CollectionUtil.isEmpty(dto.getIdList())){
            return Collections.emptyList();
        }
        return dynamicFormMetadataMapper.getFormInfoList(dto);
    }

    /**
     * 保存表单权限配置
     */
    private void saveFormPermissions(Long formId, DynamicFormConfigDTO configDTO) {
        // 保存发起权限列表
        if (configDTO.getInitiatorPermissionList() != null && !configDTO.getInitiatorPermissionList().isEmpty()) {
            List<BDynamicFormInitiatorPermissions> initiatorEntities = configDTO.getInitiatorPermissionList().stream()
                    .map(perm -> perm.convertToEntity(formId))
                    .toList();
            initiatorPermissionsService.saveBatch(initiatorEntities);
        }

        // 保存管理员权限列表
        if (configDTO.getAdminPermissionList() != null && !configDTO.getAdminPermissionList().isEmpty()) {
            List<BDynamicFormAdminPermissions> adminEntities = configDTO.getAdminPermissionList().stream()
                    .map(perm -> perm.convertToEntity(formId))
                    .toList();
            adminPermissionsService.saveBatch(adminEntities);
        }
    }

    /**
     * 更新表单权限配置
     */
    private void updateFormPermissions(Long formId, DynamicFormConfigDTO configDTO) {
        // 删除现有权限配置
        initiatorPermissionsService.lambdaUpdate()
                .eq(com.sf.form.model.entity.BDynamicFormInitiatorPermissions::getFormId, formId)
                .remove();
        
        adminPermissionsService.lambdaUpdate()
                .eq(com.sf.form.model.entity.BDynamicFormAdminPermissions::getFormId, formId)
                .remove();

        // 保存新的权限配置
        saveFormPermissions(formId, configDTO);
    }

    /**
     * 回滚表单权限配置（用于创建失败时的回滚）
     */
    private void rollbackFormPermissions(Long formId) {
        try {
            log.info("开始回滚表单权限配置: formId={}", formId);
            
            // 删除已保存的发起权限配置
            initiatorPermissionsService.lambdaUpdate()
                    .eq(com.sf.form.model.entity.BDynamicFormInitiatorPermissions::getFormId, formId)
                    .remove();
            
            // 删除已保存的管理员权限配置
            adminPermissionsService.lambdaUpdate()
                    .eq(com.sf.form.model.entity.BDynamicFormAdminPermissions::getFormId, formId)
                    .remove();
            
            log.info("表单权限配置回滚完成: formId={}", formId);
        } catch (Exception e) {
            log.error("回滚表单权限配置失败: formId={}", formId, e);
            // 权限配置回滚失败不影响主流程，只记录错误日志
        }
    }

    /**
     * 回滚表单权限配置到原始状态（用于更新失败时的回滚）
     */
    private void rollbackFormPermissionsToOriginal(Long formId, DynamicFormConfigDTO originalConfigDTO) {
        try {
            log.info("开始回滚表单权限配置到原始状态: formId={}", formId);
            
            // 删除当前权限配置
            initiatorPermissionsService.lambdaUpdate()
                    .eq(com.sf.form.model.entity.BDynamicFormInitiatorPermissions::getFormId, formId)
                    .remove();
            
            adminPermissionsService.lambdaUpdate()
                    .eq(com.sf.form.model.entity.BDynamicFormAdminPermissions::getFormId, formId)
                    .remove();

            // 恢复原始权限配置
            if (originalConfigDTO != null) {
                saveFormPermissions(formId, originalConfigDTO);
            }
            
            log.info("表单权限配置回滚到原始状态完成: formId={}", formId);
        } catch (Exception e) {
            log.error("回滚表单权限配置到原始状态失败: formId={}", formId, e);
            // 权限配置回滚失败不影响主流程，只记录错误日志
        }
    }

} 