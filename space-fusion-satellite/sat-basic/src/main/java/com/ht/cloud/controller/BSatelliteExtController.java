package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.entity.BSatelliteExt;
import com.ht.cloud.model.enums.SatelliteExtTypeEnum;
import com.ht.cloud.service.IBSatelliteExtService;
import com.sf.api.dto.basic.SatelliteExtDTO;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

/**
 * 卫星扩展配置接口
 */
@Tag(name = "satelliteExtController", description = "卫星扩展配置")
@SatPermission(apiDesc = "卫星扩展配置")
@Slf4j
@RestController
@RequestMapping("/satelliteExt")
public class BSatelliteExtController {

    @Autowired
    private IBSatelliteExtService satelliteExtService;

    /**
     * 查询卫星扩展配置列表，可按 satelliteId / type 筛选
     */
    @Operation(summary = "查询卫星扩展配置列表", description = "可按satelliteId/type筛选")
    @SatPermission(apiDesc = "查询卫星扩展配置列表")
    @PostMapping("/list")
    public CommonResponse<List<BSatelliteExt>> list(@RequestBody(required = false) BSatelliteExt query) {
        Long satelliteId = query == null ? null : query.getSatelliteId();
        SatelliteExtTypeEnum type = query == null ? null : query.getType();
        List<BSatelliteExt> list = satelliteExtService.lambdaQuery()
                .eq(satelliteId != null, BSatelliteExt::getSatelliteId, satelliteId)
                .eq(type != null, BSatelliteExt::getType, type)
                .orderByDesc(BSatelliteExt::getCreateAt)
                .list();
        return CommonResponse.success(list);
    }

    /**
     * 根据id查询卫星扩展配置
     */
    @Operation(summary = "根据id查询卫星扩展配置", description = "根据id查询")
    @SatPermission(apiDesc = "根据id查询卫星扩展配置")
    @PostMapping("/getById")
    public CommonResponse<BSatelliteExt> getById(@RequestParam("id") Long id) {
        return CommonResponse.success(satelliteExtService.getById(id));
    }

    /**
     * 新增卫星扩展配置
     */
    @Operation(summary = "新增卫星扩展配置", description = "新增")
    @SatPermission(apiDesc = "新增卫星扩展配置")
    @PostMapping("/save")
    public CommonResponse<?> save(@RequestBody @Valid BSatelliteExt entity) {
        // 校验 valueJson 格式
        String valueError = entity.validateValue();
        if (valueError != null) {
            return CommonResponse.validateError(valueError);
        }
        // 校验 satellite_id + type 唯一
        boolean exists = satelliteExtService.lambdaQuery()
                .eq(BSatelliteExt::getSatelliteId, entity.getSatelliteId())
                .eq(BSatelliteExt::getType, entity.getType())
                .count() > 0;
        if (exists) {
            return CommonResponse.error("同一卫星id+type已存在配置");
        }
        entity.setCreateAt(LocalDateTime.now());
        boolean ok = satelliteExtService.save(entity);
        return ok ? CommonResponse.success() : CommonResponse.error("新增失败");
    }

    /**
     * 修改卫星扩展配置
     */
    @Operation(summary = "修改卫星扩展配置", description = "修改")
    @SatPermission(apiDesc = "修改卫星扩展配置")
    @PostMapping("/update")
    public CommonResponse<?> update(@RequestBody @Valid BSatelliteExt entity) {
        if (ObjectUtil.isNull(entity.getId())) {
            return CommonResponse.validateError("id不能为空");
        }
        // 校验 valueJson 格式
        String valueError = entity.validateValue();
        if (valueError != null) {
            return CommonResponse.validateError(valueError);
        }
        // 校验 satellite_id + type 唯一(排除自身)
        boolean exists = satelliteExtService.lambdaQuery()
                .ne(BSatelliteExt::getId, entity.getId())
                .eq(BSatelliteExt::getSatelliteId, entity.getSatelliteId())
                .eq(BSatelliteExt::getType, entity.getType())
                .count() > 0;
        if (exists) {
            return CommonResponse.error("同一卫星id+type已存在配置");
        }
        entity.setUpdateAt(LocalDateTime.now());
        boolean ok = satelliteExtService.updateById(entity);
        return ok ? CommonResponse.success() : CommonResponse.error("修改失败");
    }

    /**
     * 删除卫星扩展配置
     */
    @Operation(summary = "删除卫星扩展配置", description = "删除")
    @SatPermission(apiDesc = "删除卫星扩展配置")
    @PostMapping("/delete")
    public CommonResponse<?> delete(@RequestParam("id") Long id) {
        boolean ok = satelliteExtService.removeById(id);
        return ok ? CommonResponse.success() : CommonResponse.error("删除失败");
    }

    /**
     * 按 satellite_id 列表 + type 批量查询卫星扩展配置(供其它服务 Feign 调用)。
     */
    @Operation(summary = "批量查询卫星扩展配置", description = "按satelliteIds+type批量查询")
    @SatPermission(apiDesc = "批量查询卫星扩展配置")
    @PostMapping("/listBySatelliteIdsAndType")
    public CommonResponse<List<SatelliteExtDTO>> listBySatelliteIdsAndType(@RequestParam("satelliteIds") List<Long> satelliteIds,
                                                                          @RequestParam("type") String type) {
        if (CollectionUtil.isEmpty(satelliteIds) || type == null || type.isBlank()) {
            return CommonResponse.success(Collections.emptyList());
        }
        List<BSatelliteExt> list = satelliteExtService.listBySatelliteIdsAndType(satelliteIds, type);
        List<SatelliteExtDTO> dtoList = list.stream()
                .map(e -> SatelliteExtDTO.builder()
                        .satelliteId(e.getSatelliteId())
                        .type(e.getType())
                        .valueJson(e.getValueJson())
                        .build())
                .toList();
        return CommonResponse.success(dtoList);
    }
}
