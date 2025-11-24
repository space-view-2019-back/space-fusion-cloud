package com.sf.quality.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.wave.SfWaveDictVO;
import com.sf.quality.model.dto.WaveModelCreateDTO;
import com.sf.quality.model.dto.WaveModelQueryDTO;
import com.sf.quality.model.dto.WaveModelUpdateDTO;
import com.sf.quality.model.entity.BWaveModel;
import com.sf.quality.model.entity.RWaveModelSubsystem;
import com.sf.quality.model.entity.RWaveModelSubsystemDevice;
import com.sf.quality.model.entity.RWaveModelUserRole;
import com.sf.quality.model.vo.BWaveModelVO;
import com.sf.quality.service.IBWaveModelService;
import com.sf.quality.service.IRWaveModelSubsystemService;
import com.sf.quality.service.IRWaveModelSubsystemDeviceService;
import com.sf.quality.service.IRWaveModelUserRoleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 型号管理控制器
 *
 * @author Wh
 * @since 2025-10-24
 */
@Slf4j
@RestController
@RequestMapping("/wave/model")
@RequiredArgsConstructor
@SatPermission(apiDesc = "型号管理控制器")
public class WaveModelController {

    private final IBWaveModelService bWaveModelService;
    private final IRWaveModelSubsystemService rWaveModelSubsystemService;
    private final IRWaveModelSubsystemDeviceService rWaveModelSubsystemDeviceService;
    private final IRWaveModelUserRoleService rWaveModelUserRoleService;

    /**
     * 分页查询型号列表
     */
    @PostMapping("/page")
    @SatPermission(apiDesc = "分页查询型号列表")
    public CommonResponse<IPage<BWaveModelVO>> page(@RequestBody @Valid WaveModelQueryDTO queryDTO) {
        LambdaQueryWrapper<BWaveModel> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.like(StringUtils.hasText(queryDTO.getModelCode()), BWaveModel::getModelCode, queryDTO.getModelCode())
                .like(StringUtils.hasText(queryDTO.getModelName()), BWaveModel::getModelName, queryDTO.getModelName())
                .eq(BWaveModel::getDelFlag, false)
                .orderByDesc(BWaveModel::getCreateAt);

        IPage<BWaveModel> modelPage = bWaveModelService.page(queryDTO, queryWrapper);
        
        // 转换为VO
        IPage<BWaveModelVO> voPage = modelPage.convert(model -> {
            BWaveModelVO vo = new BWaveModelVO();
            BeanUtils.copyProperties(model, vo);
            return vo;
        });

        return CommonResponse.success(voPage);
    }

    /**
     * 获取所有型号列表
     */
    @PostMapping("/list")
    @SatPermission(apiDesc = "获取所有型号列表")
    public CommonResponse<List<BWaveModelVO>> list(@RequestBody @Valid WaveModelQueryDTO queryDTO) {
        LambdaQueryWrapper<BWaveModel> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.like(StringUtils.hasText(queryDTO.getModelCode()), BWaveModel::getModelCode, queryDTO.getModelCode())
                .like(StringUtils.hasText(queryDTO.getModelName()), BWaveModel::getModelName, queryDTO.getModelName())
                .eq(BWaveModel::getDelFlag, false)
                .orderByDesc(BWaveModel::getCreateAt);

        List<BWaveModel> models = bWaveModelService.list(queryWrapper);
        
        List<BWaveModelVO> voList = models.stream().map(model -> {
            BWaveModelVO vo = new BWaveModelVO();
            BeanUtils.copyProperties(model, vo);
            return vo;
        }).toList();

        return CommonResponse.success(voList);
    }

    /**
     * 根据ID查询型号详情
     */
    @PostMapping("/getById")
    @SatPermission(apiDesc = "根据ID查询型号详情")
    public CommonResponse<BWaveModelVO> getById(@RequestParam Long id) {
        BWaveModel model = bWaveModelService.getById(id);
        if (model == null || Boolean.TRUE.equals(model.getDelFlag())) {
            throw new InvalidParamException("型号不存在");
        }

        BWaveModelVO vo = new BWaveModelVO();
        BeanUtils.copyProperties(model, vo);

        return CommonResponse.success(vo);
    }

    /**
     * 新增型号
     */
    @PostMapping("/save")
    @SatPermission(apiDesc = "新增型号")
    public CommonResponse<Boolean> save(@Valid @RequestBody WaveModelCreateDTO createDTO) {
        // 检查型号编码是否已存在
        LambdaQueryWrapper<BWaveModel> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BWaveModel::getModelCode, createDTO.getModelCode())
                .eq(BWaveModel::getDelFlag, false);
        BWaveModel existingModel = bWaveModelService.getOne(queryWrapper);
        if (existingModel != null) {
            throw new InvalidParamException("型号编码已存在");
        }

        BWaveModel model = new BWaveModel();
        BeanUtils.copyProperties(createDTO, model);
        model.setDelFlag(false);
        boolean result = bWaveModelService.save(model);
        return CommonResponse.success(result);
    }

    /**
     * 更新型号
     */
    @PostMapping("/update")
    @SatPermission(apiDesc = "更新型号")
    public CommonResponse<Boolean> update(@Valid @RequestBody WaveModelUpdateDTO updateDTO) {
        // 检查型号是否存在
        BWaveModel existingModel = bWaveModelService.getById(updateDTO.getId());
        if (existingModel == null || Boolean.TRUE.equals(existingModel.getDelFlag())) {
            throw new InvalidParamException("型号不存在");
        }

        // 检查型号编码是否与其他记录重复
        LambdaQueryWrapper<BWaveModel> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BWaveModel::getModelCode, updateDTO.getModelCode())
                .ne(BWaveModel::getId, updateDTO.getId())
                .eq(BWaveModel::getDelFlag, false);
        BWaveModel duplicateModel = bWaveModelService.getOne(queryWrapper);
        if (duplicateModel != null) {
            throw new InvalidParamException("型号编码已存在");
        }

        BWaveModel model = new BWaveModel();
        BeanUtils.copyProperties(updateDTO, model);
        boolean result = bWaveModelService.updateById(model);
        return CommonResponse.success(result);
    }

    /**
     * 删除型号（逻辑删除）
     */
    @PostMapping("/delete")
    @SatPermission(apiDesc = "删除型号")
    public CommonResponse<Boolean> delete(@RequestParam Long id) {
        BWaveModel model = bWaveModelService.getById(id);
        if (model == null || Boolean.TRUE.equals(model.getDelFlag())) {
            throw new InvalidParamException("型号不存在");
        }

        // 检查是否被型号分系统关联
        long modelSubsystemCount = rWaveModelSubsystemService.lambdaQuery()
                .eq(RWaveModelSubsystem::getModelId, id)
                .eq(RWaveModelSubsystem::getDelFlag, false)
                .count();
        if (modelSubsystemCount > 0) {
            throw new InvalidParamException("该型号已被型号分系统关联使用，无法删除");
        }

        // 检查是否被型号设备关联
        long modelSubsystemDeviceCount = rWaveModelSubsystemDeviceService.lambdaQuery()
                .eq(RWaveModelSubsystemDevice::getModelId, id)
                .eq(RWaveModelSubsystemDevice::getDelFlag, false)
                .count();
        if (modelSubsystemDeviceCount > 0) {
            throw new InvalidParamException("该型号已被型号设备关联使用，无法删除");
        }

        // 检查是否被用户型号角色关联
        long modelUserRoleCount = rWaveModelUserRoleService.lambdaQuery()
                .eq(RWaveModelUserRole::getModelId, id)
                .eq(RWaveModelUserRole::getDelFlag, false)
                .count();
        if (modelUserRoleCount > 0) {
            throw new InvalidParamException("该型号已被用户型号角色关联使用，无法删除");
        }

        model.setDelFlag(true);
        boolean result = bWaveModelService.updateById(model);
        return CommonResponse.success(result);
    }

    /**
     * 批量删除型号（逻辑删除）
     */
    @PostMapping("/batchDelete")
    @SatPermission(apiDesc = "批量删除型号")
    public CommonResponse<Boolean> batchDelete(@RequestBody List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new InvalidParamException("请选择要删除的记录");
        }

        List<BWaveModel> models = bWaveModelService.listByIds(ids);
        if (models.isEmpty()) {
            throw new InvalidParamException("未找到要删除的记录");
        }

        // 检查是否所有记录都存在且未删除
        for (BWaveModel model : models) {
            if (Boolean.TRUE.equals(model.getDelFlag())) {
                throw new InvalidParamException("存在已删除的记录，无法重复删除");
            }
        }

        // 检查是否被型号分系统关联
        long modelSubsystemCount = rWaveModelSubsystemService.lambdaQuery()
                .in(RWaveModelSubsystem::getModelId, ids)
                .eq(RWaveModelSubsystem::getDelFlag, false)
                .count();
        if (modelSubsystemCount > 0) {
            throw new InvalidParamException("存在型号已被型号分系统关联使用，无法删除");
        }

        // 检查是否被型号设备关联
        long modelSubsystemDeviceCount = rWaveModelSubsystemDeviceService.lambdaQuery()
                .in(RWaveModelSubsystemDevice::getModelId, ids)
                .eq(RWaveModelSubsystemDevice::getDelFlag, false)
                .count();
        if (modelSubsystemDeviceCount > 0) {
            throw new InvalidParamException("存在型号已被型号设备关联使用，无法删除");
        }

        // 检查是否被用户型号角色关联
        long modelUserRoleCount = rWaveModelUserRoleService.lambdaQuery()
                .in(RWaveModelUserRole::getModelId, ids)
                .eq(RWaveModelUserRole::getDelFlag, false)
                .count();
        if (modelUserRoleCount > 0) {
            throw new InvalidParamException("存在型号已被用户型号角色关联使用，无法删除");
        }

        models.forEach(model -> model.setDelFlag(true));
        boolean result = bWaveModelService.updateBatchById(models);
        return CommonResponse.success(result);
    }

    /**
     * 校验型号编码唯一性
     */
    @PostMapping("/checkModelCode")
    @SatPermission(apiDesc = "校验型号编码唯一性")
    public CommonResponse<Boolean> checkModelCode(@RequestParam String modelCode, @RequestParam(required = false) Long excludeId) {
        LambdaQueryWrapper<BWaveModel> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BWaveModel::getModelCode, modelCode)
                .eq(BWaveModel::getDelFlag, false);
        if (excludeId != null) {
            queryWrapper.ne(BWaveModel::getId, excludeId);
        }
        
        BWaveModel existingModel = bWaveModelService.getOne(queryWrapper);
        return CommonResponse.success(existingModel == null);
    }

    /**
     * 获取型号字典列表
     */
    @PostMapping("/dict/list")
    @SatPermission(apiDesc = "获取型号字典列表")
    public CommonResponse<List<SfWaveDictVO>> dictList() {
        LambdaQueryWrapper<BWaveModel> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BWaveModel::getDelFlag, false)
                .orderByDesc(BWaveModel::getCreateAt);

        List<BWaveModel> models = bWaveModelService.list(queryWrapper);
        
        List<SfWaveDictVO> dictList = models.stream().map(model -> {
            SfWaveDictVO dict = new SfWaveDictVO();
            dict.setLabel(model.getModelName());
            dict.setValue(model.getModelName());
            return dict;
        }).collect(Collectors.toList());

        return CommonResponse.success(dictList);
    }
}