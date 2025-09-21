package com.wfms.controller;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.wfms.constant.RedisGlobalConstant;
import com.wfms.constant.SystemGlobalConstant;
import com.wfms.dto.QueryEnumTO;
import com.wfms.entity.DEnumerate;
import com.sf.core.model.enums.ResponseEnum;
import com.wfms.service.IDEnumerateService;
import com.sf.core.service.IRedisService;
import com.wfms.util.JacksonUtil;
import com.wfms.vo.SelectVO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/basic")
@Api(tags = "基础接口")
@SatPermission(apiDesc = "基础接口", satellite = false)
public class BasicController {

    @Autowired
    private IDEnumerateService enumerateService;

    @Autowired
    private IRedisService redisService;

    /**
     * 获取选择框
     */
    @PostMapping("/getSelectList")
    @ApiOperation(value = "获取选择框")
    @SatPermission(apiDesc = "获取选择框", satellite = false)
    public CommonResponse<?> getSelectList(@RequestParam String type) {
        try {
            String value = enumerateService.getValue(type);
            return CommonResponse.success(JacksonUtil.jsonToList(value, SelectVO.class));
        } catch (Exception e) {
        }
        return CommonResponse.error("不支持==》》" + type);
    }

    /**
     * 获取选择框
     */
    @PostMapping("/batchGetSelectList")
    @ApiOperation(value = "批量获取选择框")
    @SatPermission(apiDesc = "批量获取选择框", satellite = false)
    public CommonResponse<?> batchGetSelectList(@RequestParam List<String> typeList) {
        try {
            return CommonResponse.success(enumerateService.lambdaQuery().in(DEnumerate::getLabel, typeList).list().stream().collect(Collectors.toMap(DEnumerate::getType, DEnumerate::transList)));
        } catch (Exception e) {
        }
        return CommonResponse.error(ResponseEnum.FAILED);
    }

    /**
     * 获取系统时间
     */
    @PostMapping("/getServerTime")
    @ApiOperation(value = "获取系统时间")
    @SatPermission(apiDesc = "获取系统时间", satellite = false)
    public CommonResponse<?> getServerTime() {
        return CommonResponse.success(LocalDateTimeUtil.formatNormal(LocalDateTime.now()));
    }

    @PostMapping("/getEnumList")
    @ApiOperation(value = "获取字典列表")
    @SatPermission(apiDesc = "获取字典列表", satellite = false)
    public CommonResponse<?> getEnumList(@Valid @RequestBody QueryEnumTO query) {
        return CommonResponse.success(enumerateService.lambdaQuery().eq(DEnumerate::getType, query.getType()).list());
    }

    @PostMapping("/updateEnum")
    @ApiOperation(value = "更新字典信息")
    @SatPermission(apiDesc = "更新字典信息", satellite = false)
    public CommonResponse<?> updateEnum(@RequestBody DEnumerate enumerate) {
        DEnumerate check = enumerateService.lambdaQuery().eq(DEnumerate::getId, enumerate.getId())
                .eq(DEnumerate::getLabel, enumerate.getLabel()).last(SystemGlobalConstant.LAST_ONE).one();
        if (ObjectUtil.isNotEmpty(enumerate)) {
            check.setValue(enumerate.getValue());
            enumerateService.saveOrUpdate(enumerate);
            redisService.hDel(RedisGlobalConstant.HASH_WFMS_ENUMS, enumerate.getLabel());
            return CommonResponse.success();
        }
        return CommonResponse.error("错误数据");
    }

}
