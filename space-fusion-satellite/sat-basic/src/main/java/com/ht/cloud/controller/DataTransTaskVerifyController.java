package com.ht.cloud.controller;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.vo.DataTransTaskVerifyVO;
import com.ht.cloud.service.IDataTransTaskVerifyService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 数传圈次核对接口
 * 上传 Excel 数传计划与数据库 b_data_transmission_task 记录核对，
 * 以及卫星代号/名称映射配置（d_custom_dict）的查询与修改
 */
@Slf4j
@Tag(name = "dataTransTaskVerifyController", description = "数传圈次核对相关的接口，包括Excel上传核对、卫星映射配置管理等功能")
@RestController
@RequestMapping("/dataTransTaskVerify")
@SatPermission(apiDesc = "数传圈次核对")
public class DataTransTaskVerifyController {

    @Autowired
    private IDataTransTaskVerifyService dataTransTaskVerifyService;

    /**
     * Excel 数传圈次核对
     */
    @PostMapping("/verify")
    @SatPermission(apiDesc = "Excel数传圈次核对")
    public CommonResponse<DataTransTaskVerifyVO> verify(MultipartFile file,
                                                        @RequestParam String startTime,
                                                        @RequestParam String endTime,
                                                        @RequestParam(defaultValue = "false") Boolean sendDingTalk) {
        if (ObjectUtil.isNull(file) || file.isEmpty()) {
            return CommonResponse.error("请上传Excel文件");
        }
        try {
            LocalDateTime startDateTime = LocalDateTimeUtil.parse(startTime, DatePattern.NORM_DATETIME_PATTERN);
            LocalDateTime endDateTime = LocalDateTimeUtil.parse(endTime, DatePattern.NORM_DATETIME_PATTERN);
            if (startDateTime == null || endDateTime == null) {
                return CommonResponse.error("时间格式错误，请使用yyyy-MM-dd HH:mm:ss格式");
            }
            return CommonResponse.success(dataTransTaskVerifyService.verify(
                    file.getInputStream(), startDateTime, endDateTime, Boolean.TRUE.equals(sendDingTalk)));
        } catch (Exception e) {
            log.error("数传圈次核对出错: {}", e.getMessage(), e);
            return CommonResponse.error("核对过程中出错: " + e.getMessage());
        }
    }

    /**
     * 获取卫星代号映射（Excel卫星代号 -> 数据库代号）
     */
    @PostMapping("/getSatelliteCodeMapping")
    @SatPermission(apiDesc = "获取卫星代号映射")
    public CommonResponse<Map<String, String>> getSatelliteCodeMapping() {
        return CommonResponse.success(dataTransTaskVerifyService.getSatelliteCodeMapping());
    }

    /**
     * 更新卫星代号映射（Excel卫星代号 -> 数据库代号）
     */
    @PostMapping("/updateSatelliteCodeMapping")
    @SatPermission(apiDesc = "更新卫星代号映射")
    public CommonResponse<Map<String, String>> updateSatelliteCodeMapping(@RequestBody Map<String, String> mapping) {
        dataTransTaskVerifyService.updateSatelliteCodeMapping(mapping);
        return CommonResponse.success(dataTransTaskVerifyService.getSatelliteCodeMapping());
    }

    /**
     * 获取卫星名称映射（Excel卫星名称 -> 数据库代号）
     */
    @PostMapping("/getSatelliteNameMapping")
    @SatPermission(apiDesc = "获取卫星名称映射")
    public CommonResponse<Map<String, String>> getSatelliteNameMapping() {
        return CommonResponse.success(dataTransTaskVerifyService.getSatelliteNameMapping());
    }

    /**
     * 更新卫星名称映射（Excel卫星名称 -> 数据库代号）
     */
    @PostMapping("/updateSatelliteNameMapping")
    @SatPermission(apiDesc = "更新卫星名称映射")
    public CommonResponse<Map<String, String>> updateSatelliteNameMapping(@RequestBody Map<String, String> mapping) {
        dataTransTaskVerifyService.updateSatelliteNameMapping(mapping);
        return CommonResponse.success(dataTransTaskVerifyService.getSatelliteNameMapping());
    }
}
