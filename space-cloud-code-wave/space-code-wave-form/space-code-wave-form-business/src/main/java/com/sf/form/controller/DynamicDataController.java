package com.sf.form.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.sf.form.model.dto.DynamicDataInsertDTO;
import com.sf.form.model.dto.DynamicDataQueryDTO;
import com.sf.form.model.enums.WaveFormDataSourceEnum;
import com.sf.form.model.vo.DynamicDataVO;
import com.sf.form.model.vo.DynamicInsertDataVo;
import com.sf.form.service.IDynamicDataService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import java.util.Map;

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
@SatPermission(apiDesc = "动态数据管理")
@RequiredArgsConstructor
public class DynamicDataController {

    private final IDynamicDataService dynamicDataService;

    /**
     * 处理查询DTO中的whetherUserData逻辑
     * 如果whetherUserData=true，则设置userId为当前登录用户ID
     * 如果是管理员，则强制将whetherUserData设置为false，允许查看所有数据
     */
    private void processWhetherUserData(DynamicDataQueryDTO queryDTO) {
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
     * 插入动态表单数据
     * 向指定表单插入主表和子表数据
     * 
     * 支持审批流程集成：
     * - 设置 enableApproval=true 可启动审批流程
     * - 支持设置审批理由、紧急程度、抄送人员等参数
     * - 支持草稿模式，仅保存数据不启动流程
     */
    @PostMapping("/insertData")
    @SatPermission(apiDesc = "插入动态表单数据")
    public CommonResponse<DynamicInsertDataVo> insertData(
            @RequestParam Long formId,
            @RequestBody @Validated DynamicDataInsertDTO insertDTO) {

        log.info("接收插入动态表单数据请求: formId={}", formId);

        try {
            Long loginId = SpaceFusionStpUtil.getLoginId();
            // 验证操作权限
            dynamicDataService.validOptData(formId, loginId);
            insertDTO.setOperatorId(loginId);
            // 外部调用必须使用服务内生成的id
            insertDTO.setCustomMainId(null);
            insertDTO.setCustomProcessId(null);
            insertDTO.setDataSource(WaveFormDataSourceEnum.WAVE_FORM);

            DynamicInsertDataVo dynamicInsertDataVo = dynamicDataService.insertData(formId, insertDTO);
            return CommonResponse.success(dynamicInsertDataVo);
        } catch (Exception e) {
            log.error("插入动态表单数据失败: formId={}", formId, e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 插入动态表单数据（内部）
     * 向指定表单插入主表和子表数据
     *
     * 支持审批流程集成：
     * - 设置 enableApproval=true 可启动审批流程
     * - 支持设置审批理由、紧急程度、抄送人员等参数
     * - 支持草稿模式，仅保存数据不启动流程
     */
    @PostMapping("/insertDataSysApi")
    @SatPermission(apiDesc = "插入动态表单数据", type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<DynamicInsertDataVo> insertDataSysApi(
            @RequestParam Long formId,
            @RequestBody @Validated DynamicDataInsertDTO insertDTO) {

        log.info("接收插入动态表单数据请求: formId={}", formId);

        try {
            // 验证操作权限
            dynamicDataService.validOptData(formId, insertDTO.getOperatorId());
            DynamicInsertDataVo dynamicInsertDataVo = dynamicDataService.insertData(formId, insertDTO);
            return CommonResponse.success(dynamicInsertDataVo);
        } catch (Exception e) {
            log.error("插入动态表单数据失败: formId={}", formId, e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 更新动态表单数据
     * 更新指定表单的主表和子表数据
     */
    @PostMapping("/updateData")
    @SatPermission(apiDesc = "更新动态表单数据")
    public CommonResponse<Boolean> updateData(
            @RequestParam Long formId,
            @RequestParam Long dataId,
            @RequestParam(required = false) Long nodeId,
            @RequestBody @Validated DynamicDataInsertDTO insertDTO) {

        log.info("接收更新动态表单数据请求: formId={}, dataId={}", formId, dataId);

        try {
            Long loginId = SpaceFusionStpUtil.getLoginId();
            // 验证操作权限
            dynamicDataService.validOptData(formId, loginId);
            insertDTO.setOperatorId(loginId);
            boolean success = dynamicDataService.updateData(formId, dataId, nodeId, insertDTO);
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
    @PostMapping("/deleteData")
    @SatPermission(apiDesc = "删除动态表单数据")
    public CommonResponse<Boolean> deleteData(
            @RequestParam Long formId,
            @RequestParam Long dataId) {

        log.info("接收删除动态表单数据请求: formId={}, dataId={}", formId, dataId);
        try {
            Long loginId = SpaceFusionStpUtil.getLoginId();
            boolean commonUser = SpaceFusionStpUtil.isCommonUser();
            boolean whetherSystemOpt = false;
            // 验证操作权限
            dynamicDataService.validOptData(formId, loginId);
            boolean delete = dynamicDataService.deleteData(formId, dataId, loginId, commonUser, whetherSystemOpt);
            if(!delete){
                return CommonResponse.errorMsg("删除失败");
            }
            return CommonResponse.success();
        } catch (Exception e) {
            log.error("删除动态表单数据失败: formId={}, dataId={}", formId, dataId, e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 删除动态表单数据 systemApi
     * 逻辑删除指定表单的主表和子表数据
     */
    @PostMapping("/deleteDataSysApi")
    @SatPermission(apiDesc = "删除动态表单数据 systemApi", type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<Boolean> deleteDataSysApi(
            @RequestParam Long formId,
            @RequestParam Long dataId) {

        log.info("接收删除动态表单数据请求: formId={}, dataId={}", formId, dataId);
        try {
            boolean whetherSystemOpt = true;
            boolean success = dynamicDataService.deleteData(formId, dataId, null, false, whetherSystemOpt);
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
    @PostMapping("/getDataById")
    @SatPermission(apiDesc = "根据ID查询动态表单数据详情")
    public CommonResponse<DynamicDataVO> getDataById(
            @RequestParam Long formId,
            @RequestParam Long dataId,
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
    @PostMapping("/page")
    @SatPermission(apiDesc = "分页查询动态表单数据")
    public CommonResponse<IPage<DynamicDataVO>> queryDataPage(
            @RequestParam Long formId,
            @RequestBody DynamicDataQueryDTO queryDTO) {

        log.debug("分页查询动态表单数据: formId={}, page={}/{}",
                formId, queryDTO.getPageNum(), queryDTO.getPageSize());

        try {
            // 处理whetherUserData逻辑
            processWhetherUserData(queryDTO);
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
    @PostMapping("/queryDataList")
    @SatPermission(apiDesc = "简单查询动态表单数据列表")
    public CommonResponse<List<DynamicDataVO>> queryDataList(
            @RequestParam Long formId,
            @RequestParam(required = false) Map<String, Object> queryConditions,
            @RequestParam(defaultValue = "20") Integer limit,
            @RequestParam(required = false, defaultValue = "true") Boolean whetherUserData) {

        log.debug("查询动态表单数据列表: formId={}, limit={}", formId, limit);

        try {
            List<DynamicDataVO> result = dynamicDataService.queryDataList(formId, queryConditions, limit, whetherUserData);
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
    @PostMapping("/countData")
    @SatPermission(apiDesc = "统计表单数据总数")
    public CommonResponse<Long> countData(
            @RequestParam Long formId,
            @RequestParam(required = false) Map<String, Object> queryConditions,
            @RequestParam(required = false, defaultValue = "false") Boolean whetherUserData) {

        log.debug("统计表单数据总数: formId={}", formId);

        try {
            Long count = dynamicDataService.countData(formId, queryConditions, whetherUserData);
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
    @PostMapping("/batchDeleteData")
    @SatPermission(apiDesc = "批量删除动态表单数据")
    public CommonResponse<Integer> batchDeleteData(
            @RequestParam Long formId,
            @RequestParam Long[] dataIds) {

        log.info("接收批量删除动态表单数据请求: formId={}, count={}", formId, dataIds.length);
        try {
            Long loginId = SpaceFusionStpUtil.getLoginId();
            boolean commonUser = SpaceFusionStpUtil.isCommonUser();
            boolean whetherSystemOpt = false;
            // 验证操作权限
            dynamicDataService.validOptData(formId, loginId);
            int successCount = dynamicDataService.batchDeleteData(formId, dataIds, loginId, commonUser, whetherSystemOpt);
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
    @PostMapping("/validateData")
    @SatPermission(apiDesc = "验证表单数据")
    public CommonResponse<String> validateData(
            @RequestParam Long formId,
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
     * 根据查询条件导出表单数据为Excel文件
     */
    @PostMapping("/exportData")
    @SatPermission(apiDesc = "导出表单数据")
    public void exportData(
            @RequestParam Long formId,
            @RequestBody DynamicDataQueryDTO queryDTO,
            HttpServletResponse response) {

        log.info("接收导出表单数据请求: formId={}", formId);

        try {
            // 处理whetherUserData逻辑
            processWhetherUserData(queryDTO);
            Map<String, Object> exportResult = dynamicDataService.exportData(formId, queryDTO);
            
            // 获取表单名称和数据
            String formName = (String) exportResult.get("formName");
            @SuppressWarnings("unchecked")
            List<String> headers = (List<String>) exportResult.get("headers");
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> data = (List<Map<String, Object>>) exportResult.get("data");
            
            // 设置响应头
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("UTF-8");
            String fileName = java.net.URLEncoder.encode(formName + "_" + System.currentTimeMillis(), "UTF-8");
            response.setHeader("Content-Disposition", "attachment;filename=" + fileName + ".xlsx");
            
            // 使用hutool生成Excel
            cn.hutool.poi.excel.ExcelWriter writer = cn.hutool.poi.excel.ExcelUtil.getWriter(true);
            
            // 写入表头
            for (int i = 0; i < headers.size(); i++) {
                writer.addHeaderAlias(headers.get(i), headers.get(i));
            }
            writer.setOnlyAlias(true);
            
            // 写入数据
            writer.write(data, true);
            
            // 输出到响应流
            writer.flush(response.getOutputStream());
            writer.close();
            
            log.info("表单数据导出成功: formId={}, formName={}, 记录数={}", formId, formName, data.size());
            
        } catch (Exception e) {
            log.error("导出表单数据失败: formId={}", formId, e);
            try {
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"status\":false,\"msg\":\"" + e.getMessage() + "\"}");
            } catch (Exception ex) {
                log.error("写入错误响应失败", ex);
            }
        }
    }

    /**
     * 高级查询接口
     * 支持复杂查询条件和自定义返回字段
     */
    @PostMapping("/advancedQuery")
    @SatPermission(apiDesc = "高级查询接口")
    public CommonResponse<IPage<DynamicDataVO>> advancedQuery(
            @RequestParam Long formId,
            @RequestBody DynamicDataQueryDTO queryDTO) {

        log.debug("高级查询动态表单数据: formId={}", formId);

        try {
            // 处理whetherUserData逻辑
            processWhetherUserData(queryDTO);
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
    @PostMapping("/overview")
    @SatPermission(apiDesc = "获取表单数据概览")
    public CommonResponse<Map<String, Object>> getDataOverview(@RequestParam Long formId) {

        log.debug("获取表单数据概览: formId={}", formId);

        try {
            Map<String, Object> overview = Map.of(
                    "totalCount", dynamicDataService.countData(formId, null, false),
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
     * 导入表单数据
     * 从Excel文件导入表单数据
     */
    @PostMapping("/importData")
    @SatPermission(apiDesc = "导入表单数据")
        public CommonResponse<Map<String, Object>> importData(
            @RequestParam Long formId,
            @RequestParam("file") org.springframework.web.multipart.MultipartFile file) {

        log.info("接收导入表单数据请求: formId={}, fileName={}", formId, file.getOriginalFilename());

        try {
            // 验证文件
            if (file.isEmpty()) {
                return CommonResponse.error("上传文件为空");
            }
            
            String fileName = file.getOriginalFilename();
            if (fileName == null || (!fileName.endsWith(".xlsx") && !fileName.endsWith(".xls"))) {
                return CommonResponse.error("文件格式不正确，仅支持Excel文件(.xlsx, .xls)");
            }
            
            Long loginId = SpaceFusionStpUtil.getLoginId();
            // 验证操作权限
            dynamicDataService.validOptData(formId, loginId);
            
            Map<String, Object> result = dynamicDataService.importData(formId, file, loginId);
            
            log.info("表单数据导入完成: formId={}, 结果={}", formId, result);
            return CommonResponse.success(result);
            
        } catch (Exception e) {
            log.error("导入表单数据失败: formId={}", formId, e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 导出表单数据导入模板
     * 生成包含表头的空Excel模板，供用户下载后填写数据再导入
     */
    @PostMapping("/exportTemplate")
    @SatPermission(apiDesc = "导出表单数据导入模板")
    public void exportTemplate(
            @RequestParam Long formId,
            HttpServletResponse response) {

        log.info("接收导出表单导入模板请求: formId={}", formId);

        try {
            Long loginId = SpaceFusionStpUtil.getLoginId();
            // 验证操作权限
            dynamicDataService.validOptData(formId, loginId);
            
            Map<String, Object> templateResult = dynamicDataService.exportTemplate(formId);
            
            // 获取表单名称和表头
            String formName = (String) templateResult.get("formName");
            @SuppressWarnings("unchecked")
            List<String> headers = (List<String>) templateResult.get("headers");
            
            // 设置响应头
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("UTF-8");
            String fileName = java.net.URLEncoder.encode(formName + "_导入模板", "UTF-8");
            response.setHeader("Content-Disposition", "attachment;filename=" + fileName + ".xlsx");
            
            // 使用hutool生成Excel
            cn.hutool.poi.excel.ExcelWriter writer = cn.hutool.poi.excel.ExcelUtil.getWriter(true);
            
            // 手动写入表头行（解决空数据时表头不显示的问题）
            writer.writeHeadRow(headers);
            
            // 输出到响应流
            writer.flush(response.getOutputStream());
            writer.close();
            
            log.info("表单导入模板导出成功: formId={}, formName={}, 表头数量={}", formId, formName, headers.size());
            
        } catch (Exception e) {
            log.error("导出表单导入模板失败: formId={}", formId, e);
            try {
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"status\":false,\"msg\":\"" + e.getMessage() + "\"}");
            } catch (Exception ex) {
                log.error("写入错误响应失败", ex);
            }
        }
    }

    /**
     * 解析导入的Excel文件并返回主表数据
     * 仅解析Excel内容返回给前端，不执行实际的数据导入操作
     * 只返回第一条数据（主表），不处理子表、附件、自定义表格和图片
     * 返回的数据格式为控件key-value对，供前端填充表单控件使用
     */
    @PostMapping("/parseImportData")
    @SatPermission(apiDesc = "解析导入Excel数据")
    public CommonResponse<Map<String, Object>> parseImportData(
            @RequestParam Long formId,
            @RequestParam("file") org.springframework.web.multipart.MultipartFile file) {

        log.info("接收解析导入Excel数据请求: formId={}, fileName={}", formId, file.getOriginalFilename());

        try {
            // 验证文件
            if (file.isEmpty()) {
                return CommonResponse.error("上传文件为空");
            }
            
            String fileName = file.getOriginalFilename();
            if (fileName == null || (!fileName.endsWith(".xlsx") && !fileName.endsWith(".xls"))) {
                return CommonResponse.error("文件格式不正确，仅支持Excel文件(.xlsx, .xls)");
            }
            
            Long loginId = SpaceFusionStpUtil.getLoginId();
            // 验证操作权限
            dynamicDataService.validOptData(formId, loginId);
            
            // 调用service层解析Excel并返回主表数据
            Map<String, Object> result = dynamicDataService.parseImportData(formId, file);
            
            log.info("Excel数据解析完成: formId={}, 主表字段数={}", formId, result.size());
            return CommonResponse.success(result);
            
        } catch (Exception e) {
            log.error("解析导入Excel数据失败: formId={}", formId, e);
            return CommonResponse.error(e.getMessage());
        }
    }


} 