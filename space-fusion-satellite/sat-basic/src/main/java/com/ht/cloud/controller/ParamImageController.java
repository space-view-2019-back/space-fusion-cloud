package com.ht.cloud.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.bo.LoginUserAuthSatellite;
import com.ht.cloud.model.dto.image.QueryParamImageDto;
import com.ht.cloud.model.entity.BParamImage;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.service.IBParamImageService;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.utils.SatStpUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;


/**
 * 参数成像接口
 */
@Slf4j
@Tag(name = "paramImageController", description = "参数成像接口相关的功能，包括参数成像数据的查询等功能")
@RestController
@SatPermission(satellite = true, apiDesc = "参数成像接口")
@RequestMapping("paramImage")
public class ParamImageController {


    @Autowired
    private IBParamImageService paramImageService;

    @Autowired
    private IBSatelliteService satelliteService;

    /**
     * 获取图片列表数据
     */
    @Operation(summary = "获取图片列表数据", description = "根据卫星及时间范围分页查询参数成像图片列表")
    @PostMapping("/list")
    @SatPermission(satellite = true, apiDesc = "获取图片列表数据")
    public CommonResponse<Page<BParamImage>> list(@RequestBody @Valid QueryParamImageDto imageDto) {
        Page<BParamImage> page = paramImageService.listPage(imageDto);
        return CommonResponse.success(page);
    }


}
