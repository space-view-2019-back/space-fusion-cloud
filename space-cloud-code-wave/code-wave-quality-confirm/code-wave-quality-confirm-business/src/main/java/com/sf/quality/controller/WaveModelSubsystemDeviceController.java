package com.sf.quality.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.quality.model.dto.WaveModelSubsystemDeviceCreateDTO;
import com.sf.quality.model.dto.WaveModelSubsystemDeviceQueryDTO;
import com.sf.quality.model.dto.WaveModelSubsystemDeviceUpdateDTO;
import com.sf.quality.model.entity.RWaveModelSubsystemDevice;
import com.sf.quality.model.vo.RWaveModelSubsystemDeviceVO;
import com.sf.quality.service.IRWaveModelSubsystemDeviceService;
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
 * 型号设备关联管理控制器
 *
 * @author Wh
 * @since 2025-10-24
 */
@Slf4j
@RestController
@RequestMapping("/wave/model/subsystem/device")
@RequiredArgsConstructor
@SatPermission(apiDesc = "型号设备关联管理控制器")
public class WaveModelSubsystemDeviceController {

    private final IRWaveModelSubsystemDeviceService rWaveModelSubsystemDeviceService;

    /**
     * 分页查询型号设备关联列表
     */
    @PostMapping("/page")
    @SatPermission(apiDesc = "分页查询型号设备关联列表")
    public CommonResponse<IPage<RWaveModelSubsystemDeviceVO>> page(@RequestBody @Valid WaveModelSubsystemDeviceQueryDTO queryDTO) {
        LambdaQueryWrapper<RWaveModelSubsystemDevice> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(queryDTO.getModelId() != null, RWaveModelSubsystemDevice::getModelId, queryDTO.getModelId())
                .eq(queryDTO.getModelSubsystemId() != null, RWaveModelSubsystemDevice::getModelSubsystemId, queryDTO.getModelSubsystemId())
                .eq(queryDTO.getDeviceId() != null, RWaveModelSubsystemDevice::getDeviceId, queryDTO.getDeviceId())
                .eq(queryDTO.getStatus() != null, RWaveModelSubsystemDevice::getStatus, queryDTO.getStatus())
                .eq(RWaveModelSubsystemDevice::getDelFlag, false)
                .orderByDesc(RWaveModelSubsystemDevice::getCreateAt);

        IPage<RWaveModelSubsystemDevice> modelSubsystemDevicePage = rWaveModelSubsystemDeviceService.page(queryDTO, queryWrapper);
        
        // 转换为VO
        IPage<RWaveModelSubsystemDeviceVO> voPage = modelSubsystemDevicePage.convert(modelSubsystemDevice -> {
            RWaveModelSubsystemDeviceVO vo = new RWaveModelSubsystemDeviceVO();
            BeanUtils.copyProperties(modelSubsystemDevice, vo);
            return vo;
        });

        return CommonResponse.success(voPage);
    }

    /**
     * 根据型号ID查询型号设备关联列表
     */
    @PostMapping("/listByModelId")
    @SatPermission(apiDesc = "根据型号ID查询型号设备关联列表")
    public CommonResponse<List<RWaveModelSubsystemDeviceVO>> listByModelId(@RequestParam Long modelId) {
        LambdaQueryWrapper<RWaveModelSubsystemDevice> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(RWaveModelSubsystemDevice::getModelId, modelId)
                .eq(RWaveModelSubsystemDevice::getDelFlag, false)
                .orderByDesc(RWaveModelSubsystemDevice::getCreateAt);

        List<RWaveModelSubsystemDevice> modelSubsystemDevices = rWaveModelSubsystemDeviceService.list(queryWrapper);
        
        List<RWaveModelSubsystemDeviceVO> voList = modelSubsystemDevices.stream().map(modelSubsystemDevice -> {
            RWaveModelSubsystemDeviceVO vo = new RWaveModelSubsystemDeviceVO();
            BeanUtils.copyProperties(modelSubsystemDevice, vo);
            return vo;
        }).toList();

        return CommonResponse.success(voList);
    }

    /**
     * 根据型号分系统关联ID查询型号设备关联列表
     */
    @PostMapping("/listByModelSubsystemId")
    @SatPermission(apiDesc = "根据型号分系统关联ID查询型号设备关联列表")
    public CommonResponse<List<RWaveModelSubsystemDeviceVO>> listByModelSubsystemId(@RequestParam Long modelSubsystemId) {
        LambdaQueryWrapper<RWaveModelSubsystemDevice> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(RWaveModelSubsystemDevice::getModelSubsystemId, modelSubsystemId)
                .eq(RWaveModelSubsystemDevice::getDelFlag, false)
                .orderByDesc(RWaveModelSubsystemDevice::getCreateAt);

        List<RWaveModelSubsystemDevice> modelSubsystemDevices = rWaveModelSubsystemDeviceService.list(queryWrapper);
        
        List<RWaveModelSubsystemDeviceVO> voList = modelSubsystemDevices.stream().map(modelSubsystemDevice -> {
            RWaveModelSubsystemDeviceVO vo = new RWaveModelSubsystemDeviceVO();
            BeanUtils.copyProperties(modelSubsystemDevice, vo);
            return vo;
        }).toList();

        return CommonResponse.success(voList);
    }

    /**
     * 根据ID查询型号设备关联详情
     */
    @PostMapping("/getById")
    @SatPermission(apiDesc = "根据ID查询型号设备关联详情")
    public CommonResponse<RWaveModelSubsystemDeviceVO> getById(@RequestParam Long id) {
        RWaveModelSubsystemDevice modelSubsystemDevice = rWaveModelSubsystemDeviceService.getById(id);
        if (modelSubsystemDevice == null || Boolean.TRUE.equals(modelSubsystemDevice.getDelFlag())) {
            throw new InvalidParamException("型号设备关联不存在");
        }

        RWaveModelSubsystemDeviceVO vo = new RWaveModelSubsystemDeviceVO();
        BeanUtils.copyProperties(modelSubsystemDevice, vo);

        return CommonResponse.success(vo);
    }

    /**
     * 新增型号设备关联
     */
    @PostMapping("/save")
    @SatPermission(apiDesc = "新增型号设备关联")
    public CommonResponse<Boolean> save(@Valid @RequestBody WaveModelSubsystemDeviceCreateDTO createDTO) {
        // 检查型号是否存在
        // 检查型号分系统关联是否存在
        // 检查设备是否存在
        // 检查关联是否已存在
        LambdaQueryWrapper<RWaveModelSubsystemDevice> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(RWaveModelSubsystemDevice::getModelId, createDTO.getModelId())
                .eq(RWaveModelSubsystemDevice::getModelSubsystemId, createDTO.getModelSubsystemId())
                .eq(RWaveModelSubsystemDevice::getDeviceId, createDTO.getDeviceId())
                .eq(RWaveModelSubsystemDevice::getDelFlag, false);
        RWaveModelSubsystemDevice existingModelSubsystemDevice = rWaveModelSubsystemDeviceService.getOne(queryWrapper);
        if (existingModelSubsystemDevice != null) {
            throw new InvalidParamException("型号设备关联已存在");
        }

        RWaveModelSubsystemDevice modelSubsystemDevice = new RWaveModelSubsystemDevice();
        BeanUtils.copyProperties(createDTO, modelSubsystemDevice);
        modelSubsystemDevice.setDelFlag(false);
        boolean result = rWaveModelSubsystemDeviceService.save(modelSubsystemDevice);
        return CommonResponse.success(result);
    }

    /**
     * 更新型号设备关联
     */
    @PostMapping("/update")
    @SatPermission(apiDesc = "更新型号设备关联")
    public CommonResponse<Boolean> update(@Valid @RequestBody WaveModelSubsystemDeviceUpdateDTO updateDTO) {
        // 检查型号设备关联是否存在
        RWaveModelSubsystemDevice existingModelSubsystemDevice = rWaveModelSubsystemDeviceService.getById(updateDTO.getId());
        if (existingModelSubsystemDevice == null || Boolean.TRUE.equals(existingModelSubsystemDevice.getDelFlag())) {
            throw new InvalidParamException("型号设备关联不存在");
        }

        // 检查关联是否与其他记录重复
        LambdaQueryWrapper<RWaveModelSubsystemDevice> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(RWaveModelSubsystemDevice::getModelId, updateDTO.getModelId())
                .eq(RWaveModelSubsystemDevice::getModelSubsystemId, updateDTO.getModelSubsystemId())
                .eq(RWaveModelSubsystemDevice::getDeviceId, updateDTO.getDeviceId())
                .ne(RWaveModelSubsystemDevice::getId, updateDTO.getId())
                .eq(RWaveModelSubsystemDevice::getDelFlag, false);
        RWaveModelSubsystemDevice duplicateModelSubsystemDevice = rWaveModelSubsystemDeviceService.getOne(queryWrapper);
        if (duplicateModelSubsystemDevice != null) {
            throw new InvalidParamException("型号设备关联已存在");
        }

        RWaveModelSubsystemDevice modelSubsystemDevice = new RWaveModelSubsystemDevice();
        BeanUtils.copyProperties(updateDTO, modelSubsystemDevice);
        boolean result = rWaveModelSubsystemDeviceService.updateById(modelSubsystemDevice);
        return CommonResponse.success(result);
    }

    /**
     * 删除型号设备关联（逻辑删除）
     */
    @PostMapping("/delete")
    @SatPermission(apiDesc = "删除型号设备关联")
    public CommonResponse<Boolean> delete(@RequestParam Long id) {
        RWaveModelSubsystemDevice modelSubsystemDevice = rWaveModelSubsystemDeviceService.getById(id);
        if (modelSubsystemDevice == null || Boolean.TRUE.equals(modelSubsystemDevice.getDelFlag())) {
            throw new InvalidParamException("型号设备关联不存在");
        }

        modelSubsystemDevice.setDelFlag(true);
        boolean result = rWaveModelSubsystemDeviceService.updateById(modelSubsystemDevice);
        return CommonResponse.success(result);
    }

    /**
     * 批量删除型号设备关联（逻辑删除）
     */
    @PostMapping("/batchDelete")
    @SatPermission(apiDesc = "批量删除型号设备关联")
    public CommonResponse<Boolean> batchDelete(@RequestBody List<Long> ids) {
        List<RWaveModelSubsystemDevice> modelSubsystemDevices = rWaveModelSubsystemDeviceService.listByIds(ids);
        if (modelSubsystemDevices.isEmpty()) {
            throw new InvalidParamException("型号设备关联不存在");
        }

        modelSubsystemDevices.forEach(modelSubsystemDevice -> modelSubsystemDevice.setDelFlag(true));
        boolean result = rWaveModelSubsystemDeviceService.updateBatchById(modelSubsystemDevices);
        return CommonResponse.success(result);
    }
}