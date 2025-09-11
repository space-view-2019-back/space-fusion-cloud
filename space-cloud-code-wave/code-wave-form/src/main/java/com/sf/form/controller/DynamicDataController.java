package com.sf.form.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.form.model.dto.DynamicDataInsertDTO;
import com.sf.form.model.dto.DynamicDataQueryDTO;
import com.sf.form.model.vo.DynamicDataVO;
import com.sf.form.service.IDynamicDataService;
import com.sf.form.service.ITableLinkageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sf.form.model.dto.FormControlConfigDTO;

/**
 * 动态数据管理
 * 提供动态表单数据操作的REST API接口
 *
 * @author CodeWave
 * @since 2024-01-01
 */
@Slf4j
@RestController
@RequestMapping("/dynamic-data")
@SatPermission(apiDesc = "动态数据管理", satellite = false)
@RequiredArgsConstructor
public class DynamicDataController {

    private final IDynamicDataService dynamicDataService;
    private final ITableLinkageService tableLinkageService;
    private final ObjectMapper objectMapper;

    /**
     * 插入动态表单数据
     * 向指定表单插入主表和子表数据
     */
    @PostMapping("/{formId}")
    @SatPermission(apiDesc = "插入动态表单数据", satellite = false)
    public CommonResponse<Long> insertData(
            @PathVariable Long formId,
            @RequestBody @Validated DynamicDataInsertDTO insertDTO) {
        
        log.info("接收插入动态表单数据请求: formId={}, enableBackendLinkage={}", formId, insertDTO.getEnableBackendLinkage());
        
        try {
            Long dataId = dynamicDataService.insertData(formId, insertDTO);
            return CommonResponse.success(dataId);
        } catch (Exception e) {
            log.error("插入动态表单数据失败: formId={}", formId, e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 更新动态表单数据
     * 更新指定表单的主表和子表数据
     */
    @PutMapping("/{formId}/{dataId}")
    @SatPermission(apiDesc = "更新动态表单数据", satellite = false)
    public CommonResponse<Boolean> updateData(
            @PathVariable Long formId,
            @PathVariable Long dataId,
            @RequestBody @Validated DynamicDataInsertDTO insertDTO) {
        
        log.info("接收更新动态表单数据请求: formId={}, dataId={}", formId, dataId);
        
        try {
            boolean success = dynamicDataService.updateData(formId, dataId, insertDTO);
            return CommonResponse.success(success);
        } catch (Exception e) {
            log.error("更新动态表单数据失败: formId={}, dataId={}", formId, dataId, e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 删除动态表单数据
     * 逻辑删除指定表单的主表和子表数据
     */
    @DeleteMapping("/{formId}/{dataId}")
    @SatPermission(apiDesc = "删除动态表单数据", satellite = false)
    public CommonResponse<Boolean> deleteData(
            @PathVariable Long formId,
            @PathVariable Long dataId,
            @RequestParam(required = false) String operatorId) {
        
        log.info("接收删除动态表单数据请求: formId={}, dataId={}", formId, dataId);
        
        try {
            boolean success = dynamicDataService.deleteData(formId, dataId, operatorId);
            return CommonResponse.success(success);
        } catch (Exception e) {
            log.error("删除动态表单数据失败: formId={}, dataId={}", formId, dataId, e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 根据ID查询动态表单数据详情
     * 查询指定表单的单条数据，包含主表和子表信息
     */
    @GetMapping("/{formId}/{dataId}")
    @SatPermission(apiDesc = "根据ID查询动态表单数据详情", satellite = false)
    public CommonResponse<DynamicDataVO> getDataById(
            @PathVariable Long formId,
            @PathVariable Long dataId,
            @RequestParam(defaultValue = "true") Boolean includeSubTables) {
        
        log.debug("查询动态表单数据详情: formId={}, dataId={}", formId, dataId);
        
        try {
            DynamicDataVO result = dynamicDataService.getDataById(formId, dataId, includeSubTables);
            return CommonResponse.success(result);
        } catch (Exception e) {
            log.error("查询动态表单数据详情失败: formId={}, dataId={}", formId, dataId, e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 分页查询动态表单数据
     * 支持条件筛选、排序和连表查询
     */
    @PostMapping("/{formId}/page")
    @SatPermission(apiDesc = "分页查询动态表单数据", satellite = false)
    public CommonResponse<IPage<DynamicDataVO>> queryDataPage(
            @PathVariable Long formId,
            @RequestBody DynamicDataQueryDTO queryDTO) {
        
        log.debug("分页查询动态表单数据: formId={}, page={}/{}", 
                  formId, queryDTO.getPageNum(), queryDTO.getPageSize());
        
        try {
            IPage<DynamicDataVO> result = dynamicDataService.queryDataPage(formId, queryDTO);
            return CommonResponse.success(result);
        } catch (Exception e) {
            log.error("分页查询动态表单数据失败: formId={}", formId, e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 简单查询动态表单数据列表
     * GET方式的简化查询接口
     */
    @GetMapping("/{formId}/list")
    @SatPermission(apiDesc = "简单查询动态表单数据列表", satellite = false)
    public CommonResponse<List<DynamicDataVO>> queryDataList(
            @PathVariable Long formId,
            @RequestParam(required = false) Map<String, Object> queryConditions,
            @RequestParam(defaultValue = "20") Integer limit) {
        
        log.debug("查询动态表单数据列表: formId={}, limit={}", formId, limit);
        
        try {
            List<DynamicDataVO> result = dynamicDataService.queryDataList(formId, queryConditions, limit);
            return CommonResponse.success(result);
        } catch (Exception e) {
            log.error("查询动态表单数据列表失败: formId={}", formId, e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 统计表单数据总数
     * 根据条件统计表单数据记录数
     */
    @GetMapping("/{formId}/count")
    @SatPermission(apiDesc = "统计表单数据总数", satellite = false)
    public CommonResponse<Long> countData(
            @PathVariable Long formId,
            @RequestParam(required = false) Map<String, Object> queryConditions) {
        
        log.debug("统计表单数据总数: formId={}", formId);
        
        try {
            Long count = dynamicDataService.countData(formId, queryConditions);
            return CommonResponse.success(count);
        } catch (Exception e) {
            log.error("统计表单数据总数失败: formId={}", formId, e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 批量删除动态表单数据
     * 批量逻辑删除多条表单数据
     */
    @DeleteMapping("/{formId}/batch")
    @SatPermission(apiDesc = "批量删除动态表单数据", satellite = false)
    public CommonResponse<Integer> batchDeleteData(
            @PathVariable Long formId,
            @RequestParam Long[] dataIds,
            @RequestParam(required = false) String operatorId) {
        
        log.info("接收批量删除动态表单数据请求: formId={}, count={}", formId, dataIds.length);
        
        try {
            int successCount = dynamicDataService.batchDeleteData(formId, dataIds, operatorId);
            return CommonResponse.success(successCount);
        } catch (Exception e) {
            log.error("批量删除动态表单数据失败: formId={}", formId, e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 验证表单数据
     * 根据表单配置验证数据的有效性
     */
    @PostMapping("/{formId}/validate")
    @SatPermission(apiDesc = "验证表单数据", satellite = false)
    public CommonResponse<String> validateData(
            @PathVariable Long formId,
            @RequestBody @Validated DynamicDataInsertDTO insertDTO) {
        
        log.debug("验证表单数据: formId={}", formId);
        
        try {
            String validationResult = dynamicDataService.validateData(formId, insertDTO);
            if (validationResult == null) {
                return CommonResponse.success("数据验证通过");
            } else {
                return CommonResponse.error(validationResult);
            }
        } catch (Exception e) {
            log.error("验证表单数据失败: formId={}", formId, e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 导出表单数据
     * 根据查询条件导出表单数据
     */
    @PostMapping("/{formId}/export")
    @SatPermission(apiDesc = "导出表单数据", satellite = false)
    public CommonResponse<Map<String, Object>> exportData(
            @PathVariable Long formId,
            @RequestBody DynamicDataQueryDTO queryDTO) {
        
        log.info("接收导出表单数据请求: formId={}", formId);
        
        try {
            Map<String, Object> exportResult = dynamicDataService.exportData(formId, queryDTO);
            return CommonResponse.success(exportResult);
        } catch (Exception e) {
            log.error("导出表单数据失败: formId={}", formId, e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 高级查询接口
     * 支持复杂查询条件和自定义返回字段
     */
    @PostMapping("/{formId}/advanced-query")
    @SatPermission(apiDesc = "高级查询接口", satellite = false)
    public CommonResponse<IPage<DynamicDataVO>> advancedQuery(
            @PathVariable Long formId,
            @RequestBody DynamicDataQueryDTO queryDTO) {
        
        log.debug("高级查询动态表单数据: formId={}", formId);
        
        try {
            // 确保启用高级查询特性
            if (queryDTO.getAdvancedConditions() == null || queryDTO.getAdvancedConditions().isEmpty()) {
                log.warn("高级查询接口未提供高级查询条件，使用普通查询");
            }
            
            IPage<DynamicDataVO> result = dynamicDataService.queryDataPage(formId, queryDTO);
            return CommonResponse.success(result);
        } catch (Exception e) {
            log.error("高级查询动态表单数据失败: formId={}", formId, e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 获取表单数据概览
     * 返回表单数据的统计信息
     */
    @GetMapping("/{formId}/overview")
    @SatPermission(apiDesc = "获取表单数据概览", satellite = false)
    public CommonResponse<Map<String, Object>> getDataOverview(@PathVariable Long formId) {
        
        log.debug("获取表单数据概览: formId={}", formId);
        
        try {
            Map<String, Object> overview = Map.of(
                "totalCount", dynamicDataService.countData(formId, null),
                "formId", formId,
                "queryTime", System.currentTimeMillis()
            );
            
            return CommonResponse.success(overview);
        } catch (Exception e) {
            log.error("获取表单数据概览失败: formId={}", formId, e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 处理表格联动触发
     * 用于前端根据源值获取目标字段的联动选项
     */
    @PostMapping("/linkage/trigger")
    @SatPermission(apiDesc = "处理表格联动触发", satellite = false)
    public CommonResponse<List<FormControlConfigDTO.OptionDTO>> processLinkageTrigger(
            @RequestBody Map<String, Object> request) {
        
        try {
            // 从请求中提取参数
            FormControlConfigDTO.TableLinkageConfigDTO linkageConfig = 
                objectMapper.convertValue(request.get("linkageConfig"), FormControlConfigDTO.TableLinkageConfigDTO.class);
            Object sourceValue = request.get("sourceValue");
            @SuppressWarnings("unchecked")
            List<FormControlConfigDTO.OptionDTO> targetOptions = 
                (List<FormControlConfigDTO.OptionDTO>) request.get("targetOptions");
            
            List<FormControlConfigDTO.OptionDTO> result = tableLinkageService.processLinkageTrigger(
                linkageConfig, sourceValue, targetOptions);
            
            return CommonResponse.success(result);
        } catch (Exception e) {
            log.error("处理表格联动触发失败", e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 获取子表中表格字段的数据
     * 用于前端获取子表中的表格数据
     */
    @GetMapping("/linkage/{formId}/{mainRecordId}/sub-table/{subTableName}/table-field/{tableFieldName}")
    @SatPermission(apiDesc = "获取子表表格字段数据", satellite = false)
    public CommonResponse<List<Map<String, Object>>> getSubTableTableData(
            @PathVariable Long formId,
            @PathVariable Long mainRecordId,
            @PathVariable String subTableName,
            @PathVariable String tableFieldName) {
        
        try {
            List<Map<String, Object>> result = tableLinkageService.getSubTableTableData(
                formId, mainRecordId, subTableName, tableFieldName);
            return CommonResponse.success(result);
        } catch (Exception e) {
            log.error("获取子表表格字段数据失败", e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 保存子表中表格字段的数据
     * 用于前端保存经过联动处理的表格数据
     */
    @PostMapping("/linkage/{formId}/{mainRecordId}/sub-table/{subTableName}/table-field/{tableFieldName}")
    @SatPermission(apiDesc = "保存子表表格字段数据", satellite = false)
    public CommonResponse<Boolean> saveSubTableTableData(
            @PathVariable Long formId,
            @PathVariable Long mainRecordId,
            @PathVariable String subTableName,
            @PathVariable String tableFieldName,
            @RequestBody List<Map<String, Object>> tableData) {
        
        try {
            tableLinkageService.saveSubTableTableData(
                formId, mainRecordId, subTableName, tableFieldName, tableData);
            return CommonResponse.success(true);
        } catch (Exception e) {
            log.error("保存子表表格字段数据失败", e);
            return CommonResponse.error(e.getMessage());
        }
    }

} 