package com.sf.form.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.sf.form.dao.mapper.DynamicFormMetadataMapper;
import com.sf.form.model.dto.DynamicFormConfigDTO;
import com.sf.form.model.entity.DynamicFormMetadata;
import com.sf.form.model.vo.DynamicFormMetadataVO;
import com.sf.form.service.IDynamicFormMetadataService;
import com.sf.form.service.IDynamicTableService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;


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
    private final ObjectMapper objectMapper;
    private final IDynamicTableService dynamicTableService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DynamicFormMetadataVO createDynamicForm(DynamicFormConfigDTO configDTO) {
        log.info("开始创建动态表单: {}", configDTO.getFormName());

        // 1. 验证表单名称唯一性
        if (checkFormNameExists(configDTO.getFormName(), null)) {
            throw new InvalidParamException("表单名称已存在: " + configDTO.getFormName());
        }

        // 2. 生成唯一的主表名称
        String mainTableName = generateUniqueMainTableName();

        // 3. 转换配置为JSON
        String formConfigJson;
        try {
            formConfigJson = objectMapper.writeValueAsString(configDTO);
        } catch (JsonProcessingException e) {
            log.error("表单配置JSON序列化失败", e);
            throw new InvalidParamException("表单配置格式错误");
        }

        // 4. 创建表单元数据
        DynamicFormMetadata metadata = new DynamicFormMetadata()
                .setFormName(configDTO.getFormName())
                .setFormDescription(configDTO.getFormDescription())
                .setFormStatus(configDTO.getFormStatus() != null ? configDTO.getFormStatus() : 0)
                .setFormConfig(formConfigJson)
                .setMainTableName(mainTableName)
                .setCreateBy(SpaceFusionStpUtil.getLoginId())
                .setCreateTime(LocalDateTime.now());

        boolean saved = save(metadata);
        if (!saved) {
            throw new InvalidParamException("保存表单元数据失败");
        }

        // 5. 创建数据库表
        try {
            dynamicTableService.createTable(mainTableName, configDTO);
            log.info("成功创建动态表: {}", mainTableName);
        } catch (Exception e) {
            log.error("创建动态表失败: {}", mainTableName, e);
            // 回滚数据，删除已保存的元数据
            removeById(metadata.getId());
            throw new InvalidParamException("创建数据库表失败: " + e.getMessage());
        }

        return convertToVO(metadata);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DynamicFormMetadataVO updateDynamicForm(Long id, DynamicFormConfigDTO configDTO) {
        log.info("开始更新动态表单: {}, ID: {}", configDTO.getFormName(), id);

        // 1. 查询现有表单
        DynamicFormMetadata existingMetadata = getById(id);
        if (existingMetadata == null) {
            throw new InvalidParamException("表单不存在: " + id);
        }

        // 2. 验证表单名称唯一性（排除自己）
        if (checkFormNameExists(configDTO.getFormName(), id)) {
            throw new InvalidParamException("表单名称已存在: " + configDTO.getFormName());
        }

        // 3. 转换配置为JSON
        String formConfigJson;
        try {
            formConfigJson = objectMapper.writeValueAsString(configDTO);
        } catch (JsonProcessingException e) {
            log.error("表单配置JSON序列化失败", e);
            throw new InvalidParamException("表单配置格式错误");
        }

        // 4. 解析旧配置用于表结构对比
        DynamicFormConfigDTO oldConfigDTO;
        try {
            oldConfigDTO = objectMapper.readValue(existingMetadata.getFormConfig(), DynamicFormConfigDTO.class);
        } catch (JsonProcessingException e) {
            log.error("解析旧表单配置失败", e);
            throw new InvalidParamException("旧表单配置格式错误");
        }

        // 5. 更新表单元数据
        existingMetadata.setFormName(configDTO.getFormName())
                .setFormDescription(configDTO.getFormDescription())
                .setFormStatus(configDTO.getFormStatus())
                .setFormConfig(formConfigJson)
                .setUpdateBy(SpaceFusionStpUtil.getLoginId())
                .setUpdateTime(LocalDateTime.now());

        boolean updated = updateById(existingMetadata);
        if (!updated) {
            throw new InvalidParamException("更新表单元数据失败");
        }

        // 6. 同步表结构更新
        try {
            dynamicTableService.syncTableStructure(existingMetadata.getMainTableName(), oldConfigDTO, configDTO);
            log.info("表单元数据和表结构更新成功: formId={}, tableName={}", id, existingMetadata.getMainTableName());
        } catch (Exception e) {
            log.error("表结构同步失败，回滚元数据更新: formId={}", id, e);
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

        // 1. 逻辑删除表单元数据
        boolean deleted = removeById(id);
        if (!deleted) {
            throw new InvalidParamException("删除表单元数据失败");
        }

        // 2. 物理删除数据库表
        try {
            dynamicTableService.dropTable(metadata.getMainTableName());
            log.info("成功删除动态表: {}", metadata.getMainTableName());
        } catch (Exception e) {
            log.warn("删除动态表失败: {}, 原因: {}", metadata.getMainTableName(), e.getMessage());
            // 表删除失败不影响元数据删除结果，只记录警告日志
        }

        return true;
    }

    @Override
    public boolean publishForm(Long id) {
        return updateFormStatus(id, 1);
    }

    @Override
    public boolean disableForm(Long id) {
        return updateFormStatus(id, 2);
    }

    @Override
    public boolean checkFormNameExists(String formName, Long excludeId) {
        if (!StringUtils.hasText(formName)) {
            return false;
        }
        String excludeIdStr = excludeId != null ? excludeId.toString() : null;
        DynamicFormMetadata existing = dynamicFormMetadataMapper.selectByFormNameExcludeId(formName, excludeIdStr);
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

    @Override
    public DynamicFormMetadataVO getFormByMainTableName(String mainTableName) {
        DynamicFormMetadata metadata = dynamicFormMetadataMapper.selectByMainTableName(mainTableName);
        if (metadata == null) {
            throw new InvalidParamException("主表名称对应的表单不存在: " + mainTableName);
        }
        return convertToVO(metadata);
    }

    @Override
    public Long countFormsByStatus(Integer formStatus) {
        return dynamicFormMetadataMapper.countByFormStatus(formStatus);
    }

    /**
     * 更新表单状态
     */
    private boolean updateFormStatus(Long id, Integer status) {
        DynamicFormMetadata metadata = getById(id);
        if (metadata == null) {
            throw new InvalidParamException("表单不存在: " + id);
        }

        metadata.setFormStatus(status);
        return updateById(metadata);
    }



    /**
     * 转换为VO
     */
    private DynamicFormMetadataVO convertToVO(DynamicFormMetadata metadata) {
        DynamicFormMetadataVO vo = new DynamicFormMetadataVO();
        BeanUtils.copyProperties(metadata, vo);
        return vo.setFormStatusWithText(metadata.getFormStatus());
    }
} 