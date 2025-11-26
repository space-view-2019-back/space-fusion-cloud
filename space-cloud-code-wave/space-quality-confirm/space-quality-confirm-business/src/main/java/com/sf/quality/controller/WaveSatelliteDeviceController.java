package com.sf.quality.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.wave.SfWaveDictVO;
import com.sf.quality.model.dto.WaveSatelliteDeviceCreateDTO;
import com.sf.quality.model.dto.WaveSatelliteDeviceQueryDTO;
import com.sf.quality.model.dto.WaveSatelliteDeviceUpdateDTO;
import com.sf.quality.model.entity.BWaveSatelliteDevice;
import com.sf.quality.model.entity.RWaveModelSubsystemDevice;
import com.sf.quality.model.vo.BWaveSatelliteDeviceVO;
import com.sf.quality.service.IBWaveSatelliteDeviceService;
import com.sf.quality.service.IRWaveModelSubsystemDeviceService;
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
 * 星上设备管理控制器
 *
 * @author Wh
 * @since 2025-10-24
 */
@Slf4j
@RestController
@RequestMapping("/wave/satellite/device")
@RequiredArgsConstructor
@SatPermission(apiDesc = "星上设备管理控制器")
public class WaveSatelliteDeviceController {

    private final IBWaveSatelliteDeviceService bWaveSatelliteDeviceService;
    private final IRWaveModelSubsystemDeviceService rWaveModelSubsystemDeviceService;

    /**
     * 分页查询星上设备列表
     */
    @PostMapping("/page")
    @SatPermission(apiDesc = "分页查询星上设备列表")
    public CommonResponse<IPage<BWaveSatelliteDeviceVO>> page(@RequestBody @Valid WaveSatelliteDeviceQueryDTO queryDTO) {
        LambdaQueryWrapper<BWaveSatelliteDevice> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.like(StringUtils.hasText(queryDTO.getDeviceCode()), BWaveSatelliteDevice::getDeviceCode, queryDTO.getDeviceCode())
                .like(StringUtils.hasText(queryDTO.getDeviceName()), BWaveSatelliteDevice::getDeviceName, queryDTO.getDeviceName())
                .eq(BWaveSatelliteDevice::getDelFlag, false)
                .orderByDesc(BWaveSatelliteDevice::getCreateAt);

        IPage<BWaveSatelliteDevice> devicePage = bWaveSatelliteDeviceService.page(queryDTO, queryWrapper);
        
        // 转换为VO
        IPage<BWaveSatelliteDeviceVO> voPage = devicePage.convert(device -> {
            BWaveSatelliteDeviceVO vo = new BWaveSatelliteDeviceVO();
            BeanUtils.copyProperties(device, vo);
            return vo;
        });

        return CommonResponse.success(voPage);
    }

    /**
     * 获取所有星上设备列表
     */
    @PostMapping("/list")
    @SatPermission(apiDesc = "获取所有星上设备列表")
    public CommonResponse<List<BWaveSatelliteDeviceVO>> list(@RequestBody @Valid WaveSatelliteDeviceQueryDTO queryDTO) {
        LambdaQueryWrapper<BWaveSatelliteDevice> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.like(StringUtils.hasText(queryDTO.getDeviceCode()), BWaveSatelliteDevice::getDeviceCode, queryDTO.getDeviceCode())
                .like(StringUtils.hasText(queryDTO.getDeviceName()), BWaveSatelliteDevice::getDeviceName, queryDTO.getDeviceName())
                .eq(BWaveSatelliteDevice::getDelFlag, false)
                .orderByDesc(BWaveSatelliteDevice::getCreateAt);

        List<BWaveSatelliteDevice> devices = bWaveSatelliteDeviceService.list(queryWrapper);
        
        List<BWaveSatelliteDeviceVO> voList = devices.stream().map(device -> {
            BWaveSatelliteDeviceVO vo = new BWaveSatelliteDeviceVO();
            BeanUtils.copyProperties(device, vo);
            return vo;
        }).toList();

        return CommonResponse.success(voList);
    }

    /**
     * 根据ID查询星上设备详情
     */
    @PostMapping("/getById")
    @SatPermission(apiDesc = "根据ID查询星上设备详情")
    public CommonResponse<BWaveSatelliteDeviceVO> getById(@RequestParam Long id) {
        BWaveSatelliteDevice device = bWaveSatelliteDeviceService.getById(id);
        if (device == null || Boolean.TRUE.equals(device.getDelFlag())) {
            throw new InvalidParamException("星上设备不存在");
        }

        BWaveSatelliteDeviceVO vo = new BWaveSatelliteDeviceVO();
        BeanUtils.copyProperties(device, vo);

        return CommonResponse.success(vo);
    }

    /**
     * 新增星上设备
     */
    @PostMapping("/save")
    @SatPermission(apiDesc = "新增星上设备")
    public CommonResponse<Boolean> save(@Valid @RequestBody WaveSatelliteDeviceCreateDTO createDTO) {
        // 检查设备代号是否已存在
        LambdaQueryWrapper<BWaveSatelliteDevice> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BWaveSatelliteDevice::getDeviceCode, createDTO.getDeviceCode())
                .eq(BWaveSatelliteDevice::getDelFlag, false);
        BWaveSatelliteDevice existingDevice = bWaveSatelliteDeviceService.getOne(queryWrapper);
        if (existingDevice != null) {
            throw new InvalidParamException("设备代号已存在");
        }

        BWaveSatelliteDevice device = new BWaveSatelliteDevice();
        BeanUtils.copyProperties(createDTO, device);
        device.setDelFlag(false);
        boolean result = bWaveSatelliteDeviceService.save(device);
        return CommonResponse.success(result);
    }

    /**
     * 更新星上设备
     */
    @PostMapping("/update")
    @SatPermission(apiDesc = "更新星上设备")
    public CommonResponse<Boolean> update(@Valid @RequestBody WaveSatelliteDeviceUpdateDTO updateDTO) {
        // 检查星上设备是否存在
        BWaveSatelliteDevice existingDevice = bWaveSatelliteDeviceService.getById(updateDTO.getId());
        if (existingDevice == null || Boolean.TRUE.equals(existingDevice.getDelFlag())) {
            throw new InvalidParamException("星上设备不存在");
        }

        // 检查设备代号是否与其他记录重复
        LambdaQueryWrapper<BWaveSatelliteDevice> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BWaveSatelliteDevice::getDeviceCode, updateDTO.getDeviceCode())
                .ne(BWaveSatelliteDevice::getId, updateDTO.getId())
                .eq(BWaveSatelliteDevice::getDelFlag, false);
        BWaveSatelliteDevice duplicateDevice = bWaveSatelliteDeviceService.getOne(queryWrapper);
        if (duplicateDevice != null) {
            throw new InvalidParamException("设备代号已存在");
        }

        BWaveSatelliteDevice device = new BWaveSatelliteDevice();
        BeanUtils.copyProperties(updateDTO, device);
        boolean result = bWaveSatelliteDeviceService.updateById(device);
        return CommonResponse.success(result);
    }

    /**
     * 删除星上设备（逻辑删除）
     */
    @PostMapping("/delete")
    @SatPermission(apiDesc = "删除星上设备")
    public CommonResponse<Boolean> delete(@RequestParam Long id) {
        BWaveSatelliteDevice device = bWaveSatelliteDeviceService.getById(id);
        if (device == null || Boolean.TRUE.equals(device.getDelFlag())) {
            throw new InvalidParamException("星上设备不存在");
        }

        // 检查是否被型号设备关联
        long modelSubsystemDeviceCount = rWaveModelSubsystemDeviceService.lambdaQuery()
                .eq(RWaveModelSubsystemDevice::getDeviceId, id)
                .eq(RWaveModelSubsystemDevice::getDelFlag, false)
                .count();
        if (modelSubsystemDeviceCount > 0) {
            throw new InvalidParamException("该设备已被型号设备关联使用，无法删除");
        }

        device.setDelFlag(true);
        boolean result = bWaveSatelliteDeviceService.updateById(device);
        return CommonResponse.success(result);
    }

    /**
     * 批量删除星上设备（逻辑删除）
     */
    @PostMapping("/batchDelete")
    @SatPermission(apiDesc = "批量删除星上设备")
    public CommonResponse<Boolean> batchDelete(@RequestBody List<Long> ids) {
        List<BWaveSatelliteDevice> devices = bWaveSatelliteDeviceService.listByIds(ids);
        if (devices.isEmpty()) {
            throw new InvalidParamException("星上设备不存在");
        }

        // 检查是否被型号设备关联
        long modelSubsystemDeviceCount = rWaveModelSubsystemDeviceService.lambdaQuery()
                .in(RWaveModelSubsystemDevice::getDeviceId, ids)
                .eq(RWaveModelSubsystemDevice::getDelFlag, false)
                .count();
        if (modelSubsystemDeviceCount > 0) {
            throw new InvalidParamException("存在设备已被型号设备关联使用，无法删除");
        }

        devices.forEach(device -> device.setDelFlag(true));
        boolean result = bWaveSatelliteDeviceService.updateBatchById(devices);
        return CommonResponse.success(result);
    }

    /**
     * 校验设备编码唯一性
     */
    @PostMapping("/checkDeviceCode")
    @SatPermission(apiDesc = "校验设备编码唯一性")
    public CommonResponse<Boolean> checkDeviceCode(@RequestParam String deviceCode, @RequestParam(required = false) Long excludeId) {
        LambdaQueryWrapper<BWaveSatelliteDevice> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BWaveSatelliteDevice::getDeviceCode, deviceCode)
                .eq(BWaveSatelliteDevice::getDelFlag, false);
        if (excludeId != null) {
            queryWrapper.ne(BWaveSatelliteDevice::getId, excludeId);
        }
        
        BWaveSatelliteDevice existingDevice = bWaveSatelliteDeviceService.getOne(queryWrapper);
        return CommonResponse.success(existingDevice == null);
    }

    /**
     * 获取星上设备字典列表
     */
    @PostMapping("/dict/list")
    @SatPermission(apiDesc = "获取星上设备字典列表")
    public CommonResponse<List<SfWaveDictVO>> dictList() {
        LambdaQueryWrapper<BWaveSatelliteDevice> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BWaveSatelliteDevice::getDelFlag, false)
                .orderByDesc(BWaveSatelliteDevice::getCreateAt);

        List<BWaveSatelliteDevice> devices = bWaveSatelliteDeviceService.list(queryWrapper);
        
        List<SfWaveDictVO> dictList = devices.stream().map(device -> {
            SfWaveDictVO dict = new SfWaveDictVO();
            dict.setLabel(device.getDeviceName());
            dict.setValue(device.getDeviceName());
            return dict;
        }).collect(Collectors.toList());

        return CommonResponse.success(dictList);
    }
}