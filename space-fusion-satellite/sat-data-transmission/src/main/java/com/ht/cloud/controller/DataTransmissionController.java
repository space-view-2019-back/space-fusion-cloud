package com.ht.cloud.controller;

import cn.hutool.core.util.IdUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.permission.PermissionHandleDto;
import com.sf.core.model.vo.VueBigSelectVO;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2021-07-20
 **/

@Slf4j
@RestController
@SatPermission(satellite = true, apiDesc = "数传管理")
@RequestMapping("dataTransmission")
public class DataTransmissionController {

    @SatPermission( apiDesc = "端口测试")
    @PostMapping(value = "/test")
    public CommonResponse<Long> test() {
        return CommonResponse.success(IdUtil.getSnowflakeNextId());
    }


}
