package com.sf.form.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.form.model.dto.DynamicFormConfigDTO;
import com.sf.form.model.enums.FormStatusEnum;
import com.sf.form.model.vo.DynamicFormMetadataVO;
import com.sf.form.service.IDynamicFormMetadataService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * 动态表单管理
 * 提供动态表单元数据的REST API接口
 *
 * @author CodeWave
 * @since 2024-01-01
 */
@Slf4j
@RestController
@RequestMapping("/dynamic-form")
@SatPermission(apiDesc = "动态表单管理", satellite = false)
@RequiredArgsConstructor
public class DynamicFormMetadataController {

    private final IDynamicFormMetadataService dynamicFormMetadataService;

    /**
     * 创建动态表单
     */
    @PostMapping
    @SatPermission(apiDesc = "创建动态表单", satellite = false)
    public CommonResponse<DynamicFormMetadataVO> createDynamicForm(
            @RequestBody @Validated DynamicFormConfigDTO configDTO) {
        
        log.info("接收创建动态表单请求: {}", configDTO.getFormName());
        configDTO.validateCreate();
        try {
            DynamicFormMetadataVO result = dynamicFormMetadataService.createDynamicForm(configDTO);
            return CommonResponse.success(result);
        } catch (Exception e) {
            log.error("创建动态表单失败", e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 更新动态表单
     */
    @PutMapping("/{id}")
    @SatPermission(apiDesc = "更新动态表单", satellite = false)
    public CommonResponse<DynamicFormMetadataVO> updateDynamicForm(
            @PathVariable Long id,
            @RequestBody @Validated DynamicFormConfigDTO configDTO) {
        
        log.info("接收更新动态表单请求: ID={}, Name={}", id, configDTO.getFormName());
        
        try {
            DynamicFormMetadataVO result = dynamicFormMetadataService.updateDynamicForm(id, configDTO);
            return CommonResponse.success(result);
        } catch (Exception e) {
            log.error("更新动态表单失败", e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 分页查询动态表单列表
     */
    @GetMapping
    @SatPermission(apiDesc = "分页查询动态表单列表", satellite = false)
    public CommonResponse<IPage<DynamicFormMetadataVO>> queryFormList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String formName,
            @RequestParam(required = false) Integer formStatus) {
        
        log.debug("查询表单列表: pageNum={}, pageSize={}, formName={}, formStatus={}", 
                  pageNum, pageSize, formName, formStatus);
        
        try {
            IPage<DynamicFormMetadataVO> result = dynamicFormMetadataService.queryFormMetadataPage(
                    pageNum, pageSize, formName, formStatus);
            return CommonResponse.success(result);
        } catch (Exception e) {
            log.error("查询表单列表失败", e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 根据ID查询表单详情
     */
    @GetMapping("/{id}")
    @SatPermission(apiDesc = "根据ID查询表单详情", satellite = false)
    public CommonResponse<DynamicFormMetadataVO> getFormDetail(@PathVariable Long id) {
        
        log.debug("查询表单详情: ID={}", id);
        
        try {
            DynamicFormMetadataVO result = dynamicFormMetadataService.getFormMetadataById(id);
            return CommonResponse.success(result);
        } catch (Exception e) {
            log.error("查询表单详情失败", e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 删除动态表单
     */
    @DeleteMapping("/{id}")
    @SatPermission(apiDesc = "删除动态表单", satellite = false)
    public CommonResponse<Boolean> deleteDynamicForm(@PathVariable Long id) {
        
        log.info("接收删除动态表单请求: ID={}", id);
        
        try {
            boolean result = dynamicFormMetadataService.deleteDynamicForm(id);
            return CommonResponse.success(result);
        } catch (Exception e) {
            log.error("删除动态表单失败", e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 发布表单
     */
    @PutMapping("/{id}/publish")
    @SatPermission(apiDesc = "发布表单", satellite = false)
    public CommonResponse<Boolean> publishForm(@PathVariable Long id) {
        
        log.info("接收发布表单请求: ID={}", id);
        
        try {
            boolean result = dynamicFormMetadataService.publishForm(id);
            return CommonResponse.success(result);
        } catch (Exception e) {
            log.error("发布表单失败", e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 禁用表单
     */
    @PutMapping("/{id}/disable")
    @SatPermission(apiDesc = "禁用表单", satellite = false)
    public CommonResponse<Boolean> disableForm(@PathVariable Long id) {
        
        log.info("接收禁用表单请求: ID={}", id);
        
        try {
            boolean result = dynamicFormMetadataService.disableForm(id);
            return CommonResponse.success(result);
        } catch (Exception e) {
            log.error("禁用表单失败", e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 根据主表名称查询表单
     */
    @GetMapping("/by-table/{mainTableName}")
    @SatPermission(apiDesc = "根据主表名称查询表单", satellite = false)
    public CommonResponse<DynamicFormMetadataVO> getFormByTableName(@PathVariable String mainTableName) {
        
        log.debug("根据主表名查询表单: {}", mainTableName);
        
        try {
            DynamicFormMetadataVO result = dynamicFormMetadataService.getFormByMainTableName(mainTableName);
            return CommonResponse.success(result);
        } catch (Exception e) {
            log.error("根据主表名查询表单失败", e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 统计表单数量
     */
    @GetMapping("/count")
    @SatPermission(apiDesc = "统计表单数量", satellite = false)
    public CommonResponse<Long> countForms(@RequestParam(required = false) FormStatusEnum formStatus) {
        
        log.debug("统计表单数量: formStatus={}", formStatus);
        
        try {
            Long count = dynamicFormMetadataService.countFormsByStatus(formStatus);
            return CommonResponse.success(count);
        } catch (Exception e) {
            log.error("统计表单数量失败", e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 检查表单名称是否存在
     */
    @GetMapping("/check-name")
    @SatPermission(apiDesc = "检查表单名称是否存在", satellite = false)
    public CommonResponse<Boolean> checkFormNameExists(
            @RequestParam String formName,
            @RequestParam(required = false) Long excludeId) {
        
        log.debug("检查表单名称: formName={}, excludeId={}", formName, excludeId);
        
        try {
            boolean exists = dynamicFormMetadataService.checkFormNameExists(formName, excludeId);
            return CommonResponse.success(exists);
        } catch (Exception e) {
            log.error("检查表单名称失败", e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 检查子表名称是否存在
     */
    @GetMapping("/check-sub-table-name")
    @SatPermission(apiDesc = "检查子表名称是否存在", satellite = false)
    public CommonResponse<Boolean> checkSubTableNameExists(@RequestParam String subTableName) {
        
        log.debug("检查子表名称: subTableName={}", subTableName);
        
        try {
            boolean exists = dynamicFormMetadataService.checkSubTableNameExists(subTableName);
            return CommonResponse.success(exists);
        } catch (Exception e) {
            log.error("检查子表名称失败", e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 生成新的子表名称
     */
    @GetMapping("/generate-sub-table-name")
    @SatPermission(apiDesc = "生成新的子表名称", satellite = false)
    public CommonResponse<String> generateNewSubTableName() {
        
        log.debug("生成新的子表名称");
        
        try {
            String subTableName = dynamicFormMetadataService.generateNewSubTableName();
            return CommonResponse.success(subTableName);
        } catch (Exception e) {
            log.error("生成子表名称失败", e);
            return CommonResponse.error(e.getMessage());
        }
    }

} 