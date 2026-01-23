package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.poi.excel.ExcelReader;
import cn.hutool.poi.excel.ExcelUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.kpi.KpiGradeScaleDTO;
import com.ht.cloud.model.dto.kpi.KpiImportRecordExcelReadDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiImportRecordDTO;
import com.ht.cloud.model.dto.kpi.SaveKpiImportRecordDTO;
import com.ht.cloud.model.entity.BKpiImportRecord;
import com.ht.cloud.model.vo.kpi.KpiImportRecordPageVo;
import com.ht.cloud.service.IBKpiImportRecordService;
import com.ht.cloud.service.IBUserKpiService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.ht.cloud.utils.ExcelUtils;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * KPI导入记录管理控制器
 * 处理KPI导入记录的增删改查和Excel导入
 *
 * @author Wh
 * @since 2026-01-22
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "KPI导入记录管理")
@RequestMapping("/kpiImportRecord")
public class KpiImportRecordController {

    @Autowired
    private IBKpiImportRecordService kpiImportRecordService;

    @Autowired
    private IBUserKpiService userKpiService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    /**
     * 导入KPI记录
     */
    @SatPermission(apiDesc = "导入KPI记录")
    @PostMapping("/import")
    public CommonResponse<?> importKpiRecord(@RequestParam("file") MultipartFile file) {
        try (InputStream inputStream = file.getInputStream();
             ExcelReader reader = ExcelUtil.getReader(inputStream)) {
            
            List<KpiImportRecordExcelReadDTO> dataList = ExcelUtils.readerSheetData(
                    reader,
                    "KPI导入数据",  // Sheet名称
                    KpiImportRecordExcelReadDTO.class
            );
            
            // 数据校验
            if (CollectionUtil.isEmpty(dataList)) {
                return CommonResponse.validateError("Excel文件中没有有效数据");
            }
            
            // 获取用户信息映射
            Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
            List<UserBasicInfoVo> userBasicInfoVoList = userBasicInfoVoMap.values().stream().collect(Collectors.toList());
            Map<String, UserBasicInfoVo> userNameToIdMap = userBasicInfoVoList.stream()
                    .collect(Collectors.toMap(UserBasicInfoVo::getNickname, user -> user, (existing, replacement) -> existing));
            
            // 获取当前登录用户ID
            Long loginUserId = SpaceFusionStpUtil.getLoginId();

            List<KpiGradeScaleDTO> kpiGradeScaleDTOList = userKpiService.getKpiGradeScale();

            // 数据校验
            for (int dataIdx = 0; dataIdx < dataList.size(); dataIdx++) {
                KpiImportRecordExcelReadDTO data = dataList.get(dataIdx);
                int rowNum = dataIdx + 2; // Excel行号从2开始（第1行是标题）
                
                // 校验考核名称
                if (StrUtil.isBlank(data.getPlanName())) {
                    throw new InvalidParamException(String.format("第 %s 行，考核名称不能为空", rowNum));
                }

                // 校验考核期
                if (StrUtil.isBlank(data.getPeriod())) {
                    throw new InvalidParamException(String.format("第 %s 行，考核期不能为空", rowNum));
                }
                
                // 校验考核期格式（能否解析出年份）
                Integer year = KpiImportRecordExcelReadDTO.parseYearFromPeriod(data.getPeriod());
                if (year == null) {
                    throw new InvalidParamException(String.format("第 %s 行，考核期格式不正确，无法识别年份：%s", rowNum, data.getPeriod()));
                }
                
                // 校验被考核人
                validUserName("考核人", rowNum, userNameToIdMap, data.getExamUserName());
                
                // 校验等级
                if (StrUtil.isBlank(data.getLevel())) {
                    throw new InvalidParamException(String.format("第 %s 行，等级不能为空", rowNum));
                }
                
                // 校验等级是否有效
                if (!userKpiService.validateLevel(data.getLevel(), kpiGradeScaleDTOList)) {
                    throw new InvalidParamException(String.format("第 %s 行，等级不存在，请选择正确的等级：%s", rowNum, data.getLevel()));
                }
            }
            
            // 转换并批量保存
            List<BKpiImportRecord> entityList = dataList.stream()
                    .map(item -> {
                        Integer year = KpiImportRecordExcelReadDTO.parseYearFromPeriod(item.getPeriod());
                        LocalDate examStartDate = LocalDate.of(year, 1, 1);
                        LocalDate examEndDate = LocalDate.of(year, 12, 31);
                        return item.transEntity(userNameToIdMap, loginUserId, examStartDate, examEndDate);
                    })
                    .collect(Collectors.toList());
            
            boolean success = kpiImportRecordService.saveBatch(entityList);
            if (!success) {
                throw new InvalidParamException("批量保存失败");
            }
            
            return CommonResponse.success("导入成功，共导入 " + entityList.size() + " 条记录");
            
        } catch (IOException e) {
            log.error("文件读取失败", e);
            return CommonResponse.error("文件读取失败：" + e.getMessage());
        } catch (Exception e) {
            log.error("数据处理异常", e);
            return CommonResponse.error("数据处理失败：" + e.getMessage());
        }
    }


    /**
     * 校验用户名是否存在
     */
    private void validUserName(String fieldName, int rowNum, Map<String, UserBasicInfoVo> userNameToIdMap, String userName) {
        if (StrUtil.isBlank(userName) || !userNameToIdMap.containsKey(userName)) {
            throw new InvalidParamException(String.format("第 %s 行，%s数据异常：当前值：%s", rowNum, fieldName, userName));
        }
    }

    /**
     * 新增KPI导入记录
     *
     * @param dto 新增DTO
     * @return 处理结果
     */
    @SatPermission(apiDesc = "新增KPI导入记录")
    @PostMapping("/add")
    public CommonResponse<?> add(@RequestBody @Valid SaveKpiImportRecordDTO dto) {
        // 获取当前登录用户ID
        Long loginUserId = SpaceFusionStpUtil.getLoginId();
        
        // 调用Service处理业务逻辑
        return kpiImportRecordService.addRecord(dto, loginUserId);
    }

    /**
     * 编辑KPI导入记录
     *
     * @param dto 编辑DTO
     * @return 处理结果
     */
    @SatPermission(apiDesc = "编辑KPI导入记录")
    @PostMapping("/edit")
    public CommonResponse<?> edit(@RequestBody @Valid SaveKpiImportRecordDTO dto) {
        // 获取当前登录用户ID
        Long loginUserId = SpaceFusionStpUtil.getLoginId();
        
        // 调用Service处理业务逻辑
        return kpiImportRecordService.editRecord(dto, loginUserId);
    }

    /**
     * 批量删除KPI导入记录
     *
     * @param ids 记录ID列表
     * @return 处理结果
     */
    @SatPermission(apiDesc = "批量删除KPI导入记录")
    @PostMapping("/delete")
    public CommonResponse<?> delete(@RequestBody List<Long> ids) {
        // 调用Service处理业务逻辑
        return kpiImportRecordService.deleteRecord(ids);
    }

    /**
     * 分页查询KPI导入记录列表
     *
     * @param queryDto 查询条件
     * @return 分页结果
     */
    @SatPermission(apiDesc = "分页查询KPI导入记录列表")
    @PostMapping("/listPage")
    public CommonResponse<Page<KpiImportRecordPageVo>> listPage(@RequestBody QueryKpiImportRecordDTO queryDto) {
        // 调用Service的分页查询方法
        Page<KpiImportRecordPageVo> resultPage = kpiImportRecordService.listPage(queryDto);
        
        return CommonResponse.success(resultPage);
    }
}
