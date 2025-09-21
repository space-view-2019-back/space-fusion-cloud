package com.sf.form.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.sf.form.dao.mapper.DynamicDataMapper;
import com.sf.form.dao.mapper.DynamicFormMetadataMapper;
import com.sf.form.model.dto.DynamicFormConfigDTO;
import com.sf.form.model.dto.FormControlConfigDTO;
import com.sf.form.model.entity.DynamicFormMetadata;
import com.sf.form.model.enums.FormControlType;
import com.sf.form.model.enums.FormStatusEnum;
import com.sf.form.model.vo.DynamicFormMetadataVO;
import com.sf.form.service.IDynamicFormMetadataService;
import com.sf.form.service.IDynamicTableService;
import com.sf.form.service.IBDynamicFormInitiatorPermissionsService;
import com.sf.form.service.IBDynamicFormAdminPermissionsService;
import com.sf.form.model.entity.BDynamicFormInitiatorPermissions;
import com.sf.form.model.entity.BDynamicFormAdminPermissions;
import com.sf.form.utils.FieldNameGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.List;


import java.time.LocalDateTime;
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

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DynamicFormMetadataVO createDynamicForm(DynamicFormConfigDTO configDTO) {
        log.info("开始创建动态表单: {}", configDTO.getFormName());

        configDTO.validateCreate();

        // 1. 验证表单名称唯一性
        if (checkFormNameExists(configDTO.getFormName(), null)) {
            throw new InvalidParamException("表单名称已存在: " + configDTO.getFormName());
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
                .setCreateTime(LocalDateTime.now());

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

        return convertToVO(metadata);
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
        DynamicFormMetadata existingMetadata = getById(id);
        if (existingMetadata == null) {
            throw new InvalidParamException("表单不存在: " + id);
        }

        // 2. 验证表单名称唯一性（排除自己）
        if (checkFormNameExists(configDTO.getFormName(), id)) {
            throw new InvalidParamException("表单名称已存在: " + configDTO.getFormName());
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


        // 6. 更新表单元数据
        existingMetadata.setFormName(configDTO.getFormName())
                .setFormDescription(configDTO.getFormDescription())
                .setFormStatus(configDTO.getFormStatus())
                .setFormConfig(formConfigJson)
                .setSubTableNames(subTableNamesJson)
                .setGroupId(configDTO.getGroupId())
                .setUpdateBy(SpaceFusionStpUtil.getLoginId())
                .setUpdateTime(LocalDateTime.now());

        boolean updated = updateById(existingMetadata);
        if (!updated) {
            throw new InvalidParamException("更新表单元数据失败");
        }

        // 7. 更新权限配置
        updateFormPermissions(id, configDTO);

        // 8. 同步表结构更新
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

        return convertToVO(existingMetadata);
    }

    @Override
    public IPage<DynamicFormMetadataVO> queryFormMetadataPage(Integer pageNum, Integer pageSize, 
                                                              String formName, Integer formStatus) {
        log.debug("分页查询表单元数据: pageNum={}, pageSize={}, formName={}, formStatus={}", 
                  pageNum, pageSize, formName, formStatus);

        Page<DynamicFormMetadata> page = new Page<>(pageNum, pageSize);
        IPage<DynamicFormMetadata> resultPage = dynamicFormMetadataMapper.selectFormMetadataPage(page, formName, formStatus);

        // 转换为VO
        IPage<DynamicFormMetadataVO> voPage = new Page<>(resultPage.getCurrent(), resultPage.getSize(), resultPage.getTotal());
        voPage.setRecords(resultPage.getRecords().stream()
                .map(this::convertToVO)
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

        metadata.setFormStatus(status);
        return updateById(metadata);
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
        return vo.setFormStatusWithText(metadata.getFormStatus());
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