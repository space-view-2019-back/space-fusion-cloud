package com.sf.quality.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.quality.model.dto.WaveModelSubsystemCreateDTO;
import com.sf.quality.model.dto.WaveModelSubsystemQueryDTO;
import com.sf.quality.model.dto.WaveModelSubsystemUpdateDTO;
import com.sf.quality.model.entity.RWaveModelSubsystem;
import com.sf.quality.model.vo.RWaveModelSubsystemVO;
import com.sf.quality.service.IRWaveModelSubsystemService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 型号分系统关联管理控制器
 *
 * @author Wh
 * @since 2025-10-24
 */
@Slf4j
@RestController
@RequestMapping("/wave/model/subsystem")
@RequiredArgsConstructor
@SatPermission(apiDesc = "型号分系统关联管理控制器")
public class WaveModelSubsystemController {

    private final IRWaveModelSubsystemService rWaveModelSubsystemService;

    /**
     * 分页查询型号分系统关联列表
     */
    @PostMapping("/page")
    @SatPermission(apiDesc = "分页查询型号分系统关联列表")
    public CommonResponse<IPage<RWaveModelSubsystemVO>> page(@RequestBody @Valid WaveModelSubsystemQueryDTO queryDTO) {
        LambdaQueryWrapper<RWaveModelSubsystem> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(queryDTO.getModelId() != null, RWaveModelSubsystem::getModelId, queryDTO.getModelId())
                .eq(queryDTO.getSubsystemId() != null, RWaveModelSubsystem::getSubsystemId, queryDTO.getSubsystemId())
                .eq(RWaveModelSubsystem::getDelFlag, false)
                .orderByDesc(RWaveModelSubsystem::getCreateAt);

        IPage<RWaveModelSubsystem> modelSubsystemPage = rWaveModelSubsystemService.page(queryDTO, queryWrapper);
        
        // 转换为VO
        IPage<RWaveModelSubsystemVO> voPage = modelSubsystemPage.convert(modelSubsystem -> {
            RWaveModelSubsystemVO vo = new RWaveModelSubsystemVO();
            BeanUtils.copyProperties(modelSubsystem, vo);
            return vo;
        });

        return CommonResponse.success(voPage);
    }

    /**
     * 根据型号ID查询型号分系统关联列表
     */
    @PostMapping("/listByModelId")
    @SatPermission(apiDesc = "根据型号ID查询型号分系统关联列表")
    public CommonResponse<List<RWaveModelSubsystemVO>> listByModelId(@RequestParam Long modelId) {
        LambdaQueryWrapper<RWaveModelSubsystem> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(RWaveModelSubsystem::getModelId, modelId)
                .eq(RWaveModelSubsystem::getDelFlag, false)
                .orderByDesc(RWaveModelSubsystem::getCreateAt);

        List<RWaveModelSubsystem> modelSubsystems = rWaveModelSubsystemService.list(queryWrapper);
        
        List<RWaveModelSubsystemVO> voList = modelSubsystems.stream().map(modelSubsystem -> {
            RWaveModelSubsystemVO vo = new RWaveModelSubsystemVO();
            BeanUtils.copyProperties(modelSubsystem, vo);
            return vo;
        }).toList();

        return CommonResponse.success(voList);
    }

    /**
     * 根据分系统ID查询型号分系统关联列表
     */
    @PostMapping("/listBySubsystemId")
    @SatPermission(apiDesc = "根据分系统ID查询型号分系统关联列表")
    public CommonResponse<List<RWaveModelSubsystemVO>> listBySubsystemId(@RequestParam Long subsystemId) {
        LambdaQueryWrapper<RWaveModelSubsystem> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(RWaveModelSubsystem::getSubsystemId, subsystemId)
                .eq(RWaveModelSubsystem::getDelFlag, false)
                .orderByDesc(RWaveModelSubsystem::getCreateAt);

        List<RWaveModelSubsystem> modelSubsystems = rWaveModelSubsystemService.list(queryWrapper);
        
        List<RWaveModelSubsystemVO> voList = modelSubsystems.stream().map(modelSubsystem -> {
            RWaveModelSubsystemVO vo = new RWaveModelSubsystemVO();
            BeanUtils.copyProperties(modelSubsystem, vo);
            return vo;
        }).toList();

        return CommonResponse.success(voList);
    }

    /**
     * 根据ID查询型号分系统关联详情
     */
    @PostMapping("/getById")
    @SatPermission(apiDesc = "根据ID查询型号分系统关联详情")
    public CommonResponse<RWaveModelSubsystemVO> getById(@RequestParam Long id) {
        RWaveModelSubsystem modelSubsystem = rWaveModelSubsystemService.getById(id);
        if (modelSubsystem == null || Boolean.TRUE.equals(modelSubsystem.getDelFlag())) {
            throw new InvalidParamException("型号分系统关联不存在");
        }

        RWaveModelSubsystemVO vo = new RWaveModelSubsystemVO();
        BeanUtils.copyProperties(modelSubsystem, vo);

        return CommonResponse.success(vo);
    }

    /**
     * 新增型号分系统关联
     */
    @PostMapping("/save")
    @SatPermission(apiDesc = "新增型号分系统关联")
    public CommonResponse<Boolean> save(@Valid @RequestBody WaveModelSubsystemCreateDTO createDTO) {
        // 检查型号是否存在
        // 检查分系统是否存在
        // 检查关联是否已存在
        LambdaQueryWrapper<RWaveModelSubsystem> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(RWaveModelSubsystem::getModelId, createDTO.getModelId())
                .eq(RWaveModelSubsystem::getSubsystemId, createDTO.getSubsystemId())
                .eq(RWaveModelSubsystem::getDelFlag, false);
        RWaveModelSubsystem existingModelSubsystem = rWaveModelSubsystemService.getOne(queryWrapper);
        if (existingModelSubsystem != null) {
            throw new InvalidParamException("型号分系统关联已存在");
        }

        RWaveModelSubsystem modelSubsystem = new RWaveModelSubsystem();
        BeanUtils.copyProperties(createDTO, modelSubsystem);
        modelSubsystem.setDelFlag(false);
        boolean result = rWaveModelSubsystemService.save(modelSubsystem);
        return CommonResponse.success(result);
    }

    /**
     * 更新型号分系统关联
     */
    @PostMapping("/update")
    @SatPermission(apiDesc = "更新型号分系统关联")
    public CommonResponse<Boolean> update(@Valid @RequestBody WaveModelSubsystemUpdateDTO updateDTO) {
        // 检查型号分系统关联是否存在
        RWaveModelSubsystem existingModelSubsystem = rWaveModelSubsystemService.getById(updateDTO.getId());
        if (existingModelSubsystem == null || Boolean.TRUE.equals(existingModelSubsystem.getDelFlag())) {
            throw new InvalidParamException("型号分系统关联不存在");
        }

        // 检查关联是否与其他记录重复
        LambdaQueryWrapper<RWaveModelSubsystem> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(RWaveModelSubsystem::getModelId, updateDTO.getModelId())
                .eq(RWaveModelSubsystem::getSubsystemId, updateDTO.getSubsystemId())
                .ne(RWaveModelSubsystem::getId, updateDTO.getId())
                .eq(RWaveModelSubsystem::getDelFlag, false);
        RWaveModelSubsystem duplicateModelSubsystem = rWaveModelSubsystemService.getOne(queryWrapper);
        if (duplicateModelSubsystem != null) {
            throw new InvalidParamException("型号分系统关联已存在");
        }

        RWaveModelSubsystem modelSubsystem = new RWaveModelSubsystem();
        BeanUtils.copyProperties(updateDTO, modelSubsystem);
        boolean result = rWaveModelSubsystemService.updateById(modelSubsystem);
        return CommonResponse.success(result);
    }

    /**
     * 删除型号分系统关联（逻辑删除）
     */
    @PostMapping("/delete")
    @SatPermission(apiDesc = "删除型号分系统关联")
    public CommonResponse<Boolean> delete(@RequestParam Long id) {
        RWaveModelSubsystem modelSubsystem = rWaveModelSubsystemService.getById(id);
        if (modelSubsystem == null || Boolean.TRUE.equals(modelSubsystem.getDelFlag())) {
            throw new InvalidParamException("型号分系统关联不存在");
        }

        modelSubsystem.setDelFlag(true);
        boolean result = rWaveModelSubsystemService.updateById(modelSubsystem);
        return CommonResponse.success(result);
    }

    /**
     * 批量删除型号分系统关联（逻辑删除）
     */
    @PostMapping("/batchDelete")
    @SatPermission(apiDesc = "批量删除型号分系统关联")
    public CommonResponse<Boolean> batchDelete(@RequestBody List<Long> ids) {
        List<RWaveModelSubsystem> modelSubsystems = rWaveModelSubsystemService.listByIds(ids);
        if (modelSubsystems.isEmpty()) {
            throw new InvalidParamException("型号分系统关联不存在");
        }

        modelSubsystems.forEach(modelSubsystem -> modelSubsystem.setDelFlag(true));
        boolean result = rWaveModelSubsystemService.updateBatchById(modelSubsystems);
        return CommonResponse.success(result);
    }
}