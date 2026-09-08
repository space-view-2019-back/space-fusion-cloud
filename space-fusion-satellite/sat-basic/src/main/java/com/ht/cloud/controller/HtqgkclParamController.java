package com.ht.cloud.controller;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.htqgkcl.QueryHtqgkclParamDto;
import com.ht.cloud.model.entity.BHtqgkclParam;
import com.ht.cloud.service.IBHtqgkclParamService;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.utils.HtqgkclUtil;
import com.ht.cloud.utils.SatStpUtil;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.ht.cloud.model.entity.BSatellite;

import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * 天气
 */
@Slf4j
@Tag(name = "htqgkclParamController", description = "天气参数管理相关的接口，包括天气参数的解析、查询等功能")
@RestController
@SatPermission(satellite = true, apiDesc = "天气参数管理")
@RequestMapping("htqgkclParam")
public class HtqgkclParamController {

    @Autowired
    private IBHtqgkclParamService htqgkclParamService;

    @Autowired
    private IBSatelliteService satelliteService;

    /**
     * 解析天气参数文件
     */
    @Operation(summary = "解析天气参数文件", description = "上传并解析天气参数XML文件导入参数")
    @PostMapping("/parseFile")
    @SatPermission(satellite = true, apiDesc = "解析天气参数文件")
    public CommonResponse<String> parseFile(MultipartFile file) {
        File tempFile = new File(ServiceUtil.instance.getTempPath() + file.getOriginalFilename());
        try {
            file.transferTo(tempFile);
            String loginUser = SatStpUtil.getLoginInfo().getUsername();
            log.info("接收成功", file.getOriginalFilename(), tempFile.getPath());
            // 02_55137_OP_HTQGKCL_B20240619_103106_0001
            String xmlCatalogNumber = tempFile.getName().split("_")[1];

            BSatellite satellite = satelliteService.lambdaQuery().select(BSatellite::getId).eq(BSatellite::getCatalogNumber, xmlCatalogNumber).one();
            if (ObjectUtil.isNull(satellite)) {
                return CommonResponse.errorMsg("不支持的解析:" + tempFile.getName());
            }
            List<BHtqgkclParam> htqgkclParamList = HtqgkclUtil.parseXml(tempFile);

            htqgkclParamList.forEach(item -> {
                item.setImportUser(loginUser);
                item.setSatelliteId(satellite.getId());
            });
            htqgkclParamService.saveBatch(htqgkclParamList);
            tempFile.delete();
            return CommonResponse.success(String.format("%s导入成功，共【%s】条", tempFile.getName(), htqgkclParamList.size()));
        } catch (IOException e) {
            log.error("报告上传失败！", e);
        }
        return CommonResponse.errorMsg("解析失败：" + tempFile.getName());
    }


    /**
     * 天气参数列表（分页）
     */
    @Operation(summary = "天气参数列表（分页）", description = "分页查询天气参数列表")
    @PostMapping("/listPage")
    @SatPermission(satellite = true, apiDesc = "天气参数列表（分页）")
    public CommonResponse<Page<BHtqgkclParam>> listPage(@RequestBody QueryHtqgkclParamDto dto) {
        return CommonResponse.success(htqgkclParamService.listPage(dto));
    }

}