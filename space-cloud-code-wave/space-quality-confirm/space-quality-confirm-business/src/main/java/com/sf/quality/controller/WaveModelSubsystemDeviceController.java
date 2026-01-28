package com.sf.quality.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.wave.SfWaveDictVO;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.sf.quality.model.dto.ModelSubsystemDeviceImportDTO;
import com.sf.quality.model.entity.BWaveModel;
import com.sf.quality.model.entity.BWaveSatelliteDevice;
import com.sf.quality.model.entity.BWaveSatelliteSubsystem;
import com.sf.quality.model.dto.WaveModelSubsystemDeviceCreateDTO;
import com.sf.quality.model.dto.WaveModelSubsystemDeviceQueryDTO;
import com.sf.quality.model.dto.WaveModelSubsystemDeviceUpdateDTO;
import com.sf.quality.model.entity.RWaveModelSubsystem;
import com.sf.quality.model.entity.RWaveModelSubsystemDevice;
import com.sf.quality.model.enums.SatelliteDeviceStatusEnum;
import com.sf.quality.model.vo.RWaveModelSubsystemDeviceVO;
import com.sf.quality.service.IBWaveModelService;
import com.sf.quality.service.IBWaveSatelliteDeviceService;
import com.sf.quality.service.IBWaveSatelliteSubsystemService;
import com.sf.quality.service.IRWaveModelSubsystemService;
import com.sf.quality.service.IRWaveModelSubsystemDeviceService;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.poi.excel.ExcelReader;
import cn.hutool.poi.excel.ExcelUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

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
    private final IBWaveModelService bWaveModelService;
    private final IBWaveSatelliteDeviceService bWaveSatelliteDeviceService;
    private final IBWaveSatelliteSubsystemService bWaveSatelliteSubsystemService;
    private final IRWaveModelSubsystemService rWaveModelSubsystemService;

    /**
     * 分页查询型号设备关联列表
     */
    @PostMapping("/page")
    @SatPermission(apiDesc = "分页查询型号设备关联列表")
    public CommonResponse<IPage<RWaveModelSubsystemDeviceVO>> page(@RequestBody @Valid WaveModelSubsystemDeviceQueryDTO queryDTO) {
        LambdaQueryWrapper<RWaveModelSubsystemDevice> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(queryDTO.getModelSubsystemId() != null, RWaveModelSubsystemDevice::getModelSubsystemId, queryDTO.getModelSubsystemId())
                .eq(queryDTO.getDeviceId() != null, RWaveModelSubsystemDevice::getDeviceId, queryDTO.getDeviceId())
                .eq(queryDTO.getStatus() != null, RWaveModelSubsystemDevice::getStatus, queryDTO.getStatus())
                .eq(RWaveModelSubsystemDevice::getDelFlag, false)
                .orderByDesc(RWaveModelSubsystemDevice::getCreateAt);

        // 精确查询：型号ID -> 通过 r_wave_model_subsystem 关联过滤
        if (queryDTO.getModelId() != null) {
            List<RWaveModelSubsystem> matchedModelSubsystems = rWaveModelSubsystemService.lambdaQuery()
                    .eq(RWaveModelSubsystem::getModelId, queryDTO.getModelId())
                    .eq(RWaveModelSubsystem::getDelFlag, false)
                    .list();
            Set<Long> matchedModelSubsystemIds = matchedModelSubsystems.stream().map(RWaveModelSubsystem::getId).collect(Collectors.toSet());
            if (matchedModelSubsystemIds.isEmpty()) {
                Page<RWaveModelSubsystemDeviceVO> empty = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
                empty.setTotal(0);
                empty.setRecords(List.of());
                return CommonResponse.<IPage<RWaveModelSubsystemDeviceVO>>success(empty);
            }
            queryWrapper.in(RWaveModelSubsystemDevice::getModelSubsystemId, matchedModelSubsystemIds);
        }

        // 模糊查询：型号名称 -> 通过 r_wave_model_subsystem 关联过滤
        if (StringUtils.hasText(queryDTO.getModelName())) {
            List<BWaveModel> matchedModels = bWaveModelService.lambdaQuery()
                    .like(BWaveModel::getModelName, queryDTO.getModelName())
                    .eq(BWaveModel::getDelFlag, false)
                    .list();
            Set<Long> matchedModelIds = matchedModels.stream().map(BWaveModel::getId).collect(Collectors.toSet());
            if (matchedModelIds.isEmpty()) {
                Page<RWaveModelSubsystemDeviceVO> empty = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
                empty.setTotal(0);
                empty.setRecords(List.of());
                return CommonResponse.<IPage<RWaveModelSubsystemDeviceVO>>success(empty);
            }
            // 通过 r_wave_model_subsystem 表关联查询 modelSubsystemId
            List<RWaveModelSubsystem> matchedModelSubsystems = rWaveModelSubsystemService.lambdaQuery()
                    .in(RWaveModelSubsystem::getModelId, matchedModelIds)
                    .eq(RWaveModelSubsystem::getDelFlag, false)
                    .list();
            Set<Long> matchedModelSubsystemIds = matchedModelSubsystems.stream().map(RWaveModelSubsystem::getId).collect(Collectors.toSet());
            if (matchedModelSubsystemIds.isEmpty()) {
                Page<RWaveModelSubsystemDeviceVO> empty = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
                empty.setTotal(0);
                empty.setRecords(List.of());
                return CommonResponse.<IPage<RWaveModelSubsystemDeviceVO>>success(empty);
            }
            queryWrapper.in(RWaveModelSubsystemDevice::getModelSubsystemId, matchedModelSubsystemIds);
        }

        // 模糊查询：设备名称 -> 过滤 deviceId
        if (StringUtils.hasText(queryDTO.getDeviceName())) {
            List<BWaveSatelliteDevice> matchedDevices = bWaveSatelliteDeviceService.lambdaQuery()
                    .like(BWaveSatelliteDevice::getDeviceName, queryDTO.getDeviceName())
                    .eq(BWaveSatelliteDevice::getDelFlag, false)
                    .list();
            Set<Long> matchedDeviceIds = matchedDevices.stream().map(BWaveSatelliteDevice::getId).collect(Collectors.toSet());
            if (matchedDeviceIds.isEmpty()) {
                Page<RWaveModelSubsystemDeviceVO> empty = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
                empty.setTotal(0);
                empty.setRecords(List.of());
                return CommonResponse.<IPage<RWaveModelSubsystemDeviceVO>>success(empty);
            }
            queryWrapper.in(RWaveModelSubsystemDevice::getDeviceId, matchedDeviceIds);
        }

        // 模糊查询：分系统名称 -> 先匹配分系统ID，再匹配型号分系统关联ID
        if (StringUtils.hasText(queryDTO.getSubsystemName())) {
            List<BWaveSatelliteSubsystem> matchedSubsystems = bWaveSatelliteSubsystemService.lambdaQuery()
                    .like(BWaveSatelliteSubsystem::getSubsystemName, queryDTO.getSubsystemName())
                    .eq(BWaveSatelliteSubsystem::getDelFlag, false)
                    .list();
            Set<Long> matchedSubsystemIds = matchedSubsystems.stream().map(BWaveSatelliteSubsystem::getId).collect(Collectors.toSet());
            if (matchedSubsystemIds.isEmpty()) {
                Page<RWaveModelSubsystemDeviceVO> empty = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
                empty.setTotal(0);
                empty.setRecords(List.of());
                return CommonResponse.<IPage<RWaveModelSubsystemDeviceVO>>success(empty);
            }
            List<RWaveModelSubsystem> matchedModelSubsystems = rWaveModelSubsystemService.lambdaQuery()
                    .in(RWaveModelSubsystem::getSubsystemId, matchedSubsystemIds)
                    .eq(RWaveModelSubsystem::getDelFlag, false)
                    .list();
            Set<Long> matchedModelSubsystemIds = matchedModelSubsystems.stream().map(RWaveModelSubsystem::getId).collect(Collectors.toSet());
            if (matchedModelSubsystemIds.isEmpty()) {
                Page<RWaveModelSubsystemDeviceVO> empty = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
                empty.setTotal(0);
                empty.setRecords(List.of());
                return CommonResponse.<IPage<RWaveModelSubsystemDeviceVO>>success(empty);
            }
            queryWrapper.in(RWaveModelSubsystemDevice::getModelSubsystemId, matchedModelSubsystemIds);
        }

        IPage<RWaveModelSubsystemDevice> modelSubsystemDevicePage = rWaveModelSubsystemDeviceService.page(queryDTO, queryWrapper);

        // 预取扩展字段所需数据（批量）
        Set<Long> deviceIds = modelSubsystemDevicePage.getRecords().stream().map(RWaveModelSubsystemDevice::getDeviceId).collect(Collectors.toSet());
        Set<Long> modelSubsystemIds = modelSubsystemDevicePage.getRecords().stream().map(RWaveModelSubsystemDevice::getModelSubsystemId).collect(Collectors.toSet());
        Map<Long, BWaveSatelliteDevice> deviceMap = deviceIds.isEmpty() ? Map.of() :
                bWaveSatelliteDeviceService.listByIds(deviceIds).stream().collect(Collectors.toMap(BWaveSatelliteDevice::getId, Function.identity()));
        Map<Long, RWaveModelSubsystem> modelSubsystemMap = modelSubsystemIds.isEmpty() ? Map.of() :
                rWaveModelSubsystemService.listByIds(modelSubsystemIds).stream().collect(Collectors.toMap(RWaveModelSubsystem::getId, Function.identity()));
        // 通过 modelSubsystem 获取 modelIds
        Set<Long> modelIds = modelSubsystemMap.values().stream().map(RWaveModelSubsystem::getModelId).collect(Collectors.toSet());
        Map<Long, BWaveModel> modelMap = modelIds.isEmpty() ? Map.of() :
                bWaveModelService.listByIds(modelIds).stream().collect(Collectors.toMap(BWaveModel::getId, Function.identity()));
        // 分系统名称映射
        Map<Long, BWaveSatelliteSubsystem> subsystemMap = modelSubsystemMap.isEmpty() ? Map.of() :
                bWaveSatelliteSubsystemService.listByIds(
                        modelSubsystemMap.values().stream().map(RWaveModelSubsystem::getSubsystemId).collect(Collectors.toSet())
                ).stream().collect(Collectors.toMap(BWaveSatelliteSubsystem::getId, Function.identity()));

        // 转换为VO
        IPage<RWaveModelSubsystemDeviceVO> voPage = modelSubsystemDevicePage.convert(modelSubsystemDevice -> {
            RWaveModelSubsystemDeviceVO vo = new RWaveModelSubsystemDeviceVO();
            BeanUtils.copyProperties(modelSubsystemDevice, vo);
            // 通过 modelSubsystem 获取 modelId 再查询 model 信息
            RWaveModelSubsystem modelSubsystem = modelSubsystemMap.get(modelSubsystemDevice.getModelSubsystemId());
            if (modelSubsystem != null) {
                vo.setModelSubsystemModelId(modelSubsystem.getModelId());
                vo.setModelSubsystemSubsystemId(modelSubsystem.getSubsystemId());
                BWaveModel model = modelMap.get(modelSubsystem.getModelId());
                if (model != null) {
                    vo.setModelCode(model.getModelCode());
                    vo.setModelName(model.getModelName());
                }
                BWaveSatelliteSubsystem subsystem = subsystemMap.get(modelSubsystem.getSubsystemId());
                if (subsystem != null) {
                    vo.setSubsystemName(subsystem.getSubsystemName());
                }
            }
            BWaveSatelliteDevice device = deviceMap.get(modelSubsystemDevice.getDeviceId());
            if (device != null) {
                vo.setDeviceCode(device.getDeviceCode());
                vo.setDeviceName(device.getDeviceName());
            }
            return vo;
        });

        return CommonResponse.success(voPage);
    }

    /**
     * 根据型号ID查询型号设备关联列表
     * 先通过 modelId 查询 r_wave_model_subsystem，再通过 modelSubsystemId 查询设备
     */
    @PostMapping("/listByModelId")
    @SatPermission(apiDesc = "根据型号ID查询型号设备关联列表")
    public CommonResponse<List<RWaveModelSubsystemDeviceVO>> listByModelId(@RequestParam Long modelId) {
        // 先通过 modelId 查询 r_wave_model_subsystem 获取 modelSubsystemIds
        List<RWaveModelSubsystem> modelSubsystems = rWaveModelSubsystemService.lambdaQuery()
                .eq(RWaveModelSubsystem::getModelId, modelId)
                .eq(RWaveModelSubsystem::getDelFlag, false)
                .list();
        
        if (modelSubsystems.isEmpty()) {
            return CommonResponse.success(List.of());
        }
        
        Set<Long> modelSubsystemIds = modelSubsystems.stream().map(RWaveModelSubsystem::getId).collect(Collectors.toSet());
        
        LambdaQueryWrapper<RWaveModelSubsystemDevice> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.in(RWaveModelSubsystemDevice::getModelSubsystemId, modelSubsystemIds)
                .eq(RWaveModelSubsystemDevice::getDelFlag, false)
                .orderByDesc(RWaveModelSubsystemDevice::getCreateAt);

        List<RWaveModelSubsystemDevice> modelSubsystemDevices = rWaveModelSubsystemDeviceService.list(queryWrapper);

        // 批量预取扩展字段数据
        Set<Long> deviceIds = modelSubsystemDevices.stream().map(RWaveModelSubsystemDevice::getDeviceId).collect(Collectors.toSet());
        Map<Long, RWaveModelSubsystem> modelSubsystemMap = modelSubsystems.stream()
                .collect(Collectors.toMap(RWaveModelSubsystem::getId, Function.identity()));
        // 通过 modelSubsystem 获取 modelIds
        Set<Long> modelIds = modelSubsystemMap.values().stream().map(RWaveModelSubsystem::getModelId).collect(Collectors.toSet());
        Map<Long, BWaveModel> modelMap = modelIds.isEmpty() ? Map.of() :
                bWaveModelService.listByIds(modelIds).stream().collect(Collectors.toMap(BWaveModel::getId, Function.identity()));
        Map<Long, BWaveSatelliteDevice> deviceMap = deviceIds.isEmpty() ? Map.of() :
                bWaveSatelliteDeviceService.listByIds(deviceIds).stream().collect(Collectors.toMap(BWaveSatelliteDevice::getId, Function.identity()));

        List<RWaveModelSubsystemDeviceVO> voList = modelSubsystemDevices.stream().map(modelSubsystemDevice -> {
            RWaveModelSubsystemDeviceVO vo = new RWaveModelSubsystemDeviceVO();
            BeanUtils.copyProperties(modelSubsystemDevice, vo);
            // 通过 modelSubsystem 获取 modelId 再查询 model 信息
            RWaveModelSubsystem modelSubsystem = modelSubsystemMap.get(modelSubsystemDevice.getModelSubsystemId());
            if (modelSubsystem != null) {
                vo.setModelSubsystemModelId(modelSubsystem.getModelId());
                vo.setModelSubsystemSubsystemId(modelSubsystem.getSubsystemId());
                BWaveModel model = modelMap.get(modelSubsystem.getModelId());
                if (model != null) {
                    vo.setModelCode(model.getModelCode());
                    vo.setModelName(model.getModelName());
                }
            }
            BWaveSatelliteDevice device = deviceMap.get(modelSubsystemDevice.getDeviceId());
            if (device != null) {
                vo.setDeviceCode(device.getDeviceCode());
                vo.setDeviceName(device.getDeviceName());
            }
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

        // 批量预取扩展字段数据
        Set<Long> deviceIds = modelSubsystemDevices.stream().map(RWaveModelSubsystemDevice::getDeviceId).collect(Collectors.toSet());
        Set<Long> modelSubsystemIds = modelSubsystemDevices.stream().map(RWaveModelSubsystemDevice::getModelSubsystemId).collect(Collectors.toSet());
        Map<Long, RWaveModelSubsystem> modelSubsystemMap = modelSubsystemIds.isEmpty() ? Map.of() :
                rWaveModelSubsystemService.listByIds(modelSubsystemIds).stream().collect(Collectors.toMap(RWaveModelSubsystem::getId, Function.identity()));
        // 通过 modelSubsystem 获取 modelIds
        Set<Long> modelIds = modelSubsystemMap.values().stream().map(RWaveModelSubsystem::getModelId).collect(Collectors.toSet());
        Map<Long, BWaveModel> modelMap = modelIds.isEmpty() ? Map.of() :
                bWaveModelService.listByIds(modelIds).stream().collect(Collectors.toMap(BWaveModel::getId, Function.identity()));
        Map<Long, BWaveSatelliteDevice> deviceMap = deviceIds.isEmpty() ? Map.of() :
                bWaveSatelliteDeviceService.listByIds(deviceIds).stream().collect(Collectors.toMap(BWaveSatelliteDevice::getId, Function.identity()));

        List<RWaveModelSubsystemDeviceVO> voList = modelSubsystemDevices.stream().map(modelSubsystemDevice -> {
            RWaveModelSubsystemDeviceVO vo = new RWaveModelSubsystemDeviceVO();
            BeanUtils.copyProperties(modelSubsystemDevice, vo);
            // 通过 modelSubsystem 获取 modelId 再查询 model 信息
            RWaveModelSubsystem modelSubsystem = modelSubsystemMap.get(modelSubsystemDevice.getModelSubsystemId());
            if (modelSubsystem != null) {
                vo.setModelSubsystemModelId(modelSubsystem.getModelId());
                vo.setModelSubsystemSubsystemId(modelSubsystem.getSubsystemId());
                BWaveModel model = modelMap.get(modelSubsystem.getModelId());
                if (model != null) {
                    vo.setModelCode(model.getModelCode());
                    vo.setModelName(model.getModelName());
                }
            }
            BWaveSatelliteDevice device = deviceMap.get(modelSubsystemDevice.getDeviceId());
            if (device != null) {
                vo.setDeviceCode(device.getDeviceCode());
                vo.setDeviceName(device.getDeviceName());
            }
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
        // 通过 modelSubsystem 获取 modelId 再查询 model 信息
        RWaveModelSubsystem modelSubsystem = rWaveModelSubsystemService.getById(modelSubsystemDevice.getModelSubsystemId());
        if (modelSubsystem != null) {
            vo.setModelSubsystemModelId(modelSubsystem.getModelId());
            vo.setModelSubsystemSubsystemId(modelSubsystem.getSubsystemId());
            BWaveModel model = bWaveModelService.getById(modelSubsystem.getModelId());
            if (model != null) {
                vo.setModelCode(model.getModelCode());
                vo.setModelName(model.getModelName());
            }
        }
        BWaveSatelliteDevice device = bWaveSatelliteDeviceService.getById(modelSubsystemDevice.getDeviceId());
        if (device != null) {
            vo.setDeviceCode(device.getDeviceCode());
            vo.setDeviceName(device.getDeviceName());
        }

        return CommonResponse.success(vo);
    }

    /**
     * 新增型号设备关联
     */
    @PostMapping("/save")
    @SatPermission(apiDesc = "新增型号设备关联")
    public CommonResponse<Boolean> save(@Valid @RequestBody WaveModelSubsystemDeviceCreateDTO createDTO) {
        // 检查型号分系统关联是否存在
        RWaveModelSubsystem modelSubsystem = rWaveModelSubsystemService.getById(createDTO.getModelSubsystemId());
        if (modelSubsystem == null || Boolean.TRUE.equals(modelSubsystem.getDelFlag())) {
            throw new InvalidParamException("型号分系统关联不存在");
        }
        // 检查设备是否存在
        BWaveSatelliteDevice device = bWaveSatelliteDeviceService.getById(createDTO.getDeviceId());
        if (device == null || Boolean.TRUE.equals(device.getDelFlag())) {
            throw new InvalidParamException("设备不存在");
        }
        // 检查关联是否已存在
        LambdaQueryWrapper<RWaveModelSubsystemDevice> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(RWaveModelSubsystemDevice::getModelSubsystemId, createDTO.getModelSubsystemId())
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
        // 检查型号分系统关联是否存在
        RWaveModelSubsystem modelSubsystem = rWaveModelSubsystemService.getById(updateDTO.getModelSubsystemId());
        if (modelSubsystem == null || Boolean.TRUE.equals(modelSubsystem.getDelFlag())) {
            throw new InvalidParamException("型号分系统关联不存在");
        }

        // 检查关联是否与其他记录重复
        LambdaQueryWrapper<RWaveModelSubsystemDevice> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(RWaveModelSubsystemDevice::getModelSubsystemId, updateDTO.getModelSubsystemId())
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

    /**
     * 获取型号设备字典列表
     * 第一层是型号，第二层是分系统，第三层是设备
     */
    @PostMapping("/dict/list")
    @SatPermission(apiDesc = "获取型号设备字典列表")
    public CommonResponse<List<SfWaveDictVO>> dictList() {
        // 查询所有型号设备关联
        LambdaQueryWrapper<RWaveModelSubsystemDevice> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(RWaveModelSubsystemDevice::getDelFlag, false)
                .orderByDesc(RWaveModelSubsystemDevice::getCreateAt);
        List<RWaveModelSubsystemDevice> modelSubsystemDevices = rWaveModelSubsystemDeviceService.list(queryWrapper);

        // 批量查询设备和型号分系统信息
        Set<Long> modelSubsystemIds = modelSubsystemDevices.stream().map(RWaveModelSubsystemDevice::getModelSubsystemId).collect(Collectors.toSet());
        Set<Long> deviceIds = modelSubsystemDevices.stream().map(RWaveModelSubsystemDevice::getDeviceId).collect(Collectors.toSet());
        
        Map<Long, RWaveModelSubsystem> modelSubsystemMap = modelSubsystemIds.isEmpty() ? Map.of() :
                rWaveModelSubsystemService.listByIds(modelSubsystemIds).stream().collect(Collectors.toMap(RWaveModelSubsystem::getId, Function.identity()));
        // 通过 modelSubsystem 获取 modelIds 和 subsystemIds
        Set<Long> modelIds = modelSubsystemMap.values().stream().map(RWaveModelSubsystem::getModelId).collect(Collectors.toSet());
        Set<Long> subsystemIds = modelSubsystemMap.values().stream().map(RWaveModelSubsystem::getSubsystemId).collect(Collectors.toSet());
        Map<Long, BWaveModel> modelMap = modelIds.isEmpty() ? Map.of() :
                bWaveModelService.listByIds(modelIds).stream().collect(Collectors.toMap(BWaveModel::getId, Function.identity()));
        Map<Long, BWaveSatelliteSubsystem> subsystemMap = subsystemIds.isEmpty() ? Map.of() :
                bWaveSatelliteSubsystemService.listByIds(subsystemIds).stream().collect(Collectors.toMap(BWaveSatelliteSubsystem::getId, Function.identity()));
        Map<Long, BWaveSatelliteDevice> deviceMap = deviceIds.isEmpty() ? Map.of() :
                bWaveSatelliteDeviceService.listByIds(deviceIds).stream().collect(Collectors.toMap(BWaveSatelliteDevice::getId, Function.identity()));

        // 按型号分组（通过 modelSubsystem 获取 modelId）
        Map<Long, List<RWaveModelSubsystemDevice>> modelGroupMap = modelSubsystemDevices.stream()
                .collect(Collectors.groupingBy(msd -> {
                    RWaveModelSubsystem modelSubsystem = modelSubsystemMap.get(msd.getModelSubsystemId());
                    return modelSubsystem != null ? modelSubsystem.getModelId() : -1L;
                }));

        // 构建字典树：型号 -> 分系统 -> 设备
        List<SfWaveDictVO> dictList = new ArrayList<>();
        for (Map.Entry<Long, List<RWaveModelSubsystemDevice>> modelEntry : modelGroupMap.entrySet()) {
            Long modelId = modelEntry.getKey();
            if (modelId == -1L) {
                continue;
            }
            BWaveModel model = modelMap.get(modelId);
            if (model == null) {
                continue;
            }

            SfWaveDictVO modelDict = new SfWaveDictVO();
            modelDict.setLabel(model.getModelName());
            modelDict.setValue(model.getModelName());

            // 按分系统分组（通过 modelSubsystem 获取 subsystemId）
            Map<Long, List<RWaveModelSubsystemDevice>> subsystemGroupMap = modelEntry.getValue().stream()
                    .collect(Collectors.groupingBy(msd -> {
                        RWaveModelSubsystem modelSubsystem = modelSubsystemMap.get(msd.getModelSubsystemId());
                        return modelSubsystem != null ? modelSubsystem.getSubsystemId() : -1L;
                    }));

            // 构建该型号下的分系统列表
            List<SfWaveDictVO> subsystemList = new ArrayList<>();
            for (Map.Entry<Long, List<RWaveModelSubsystemDevice>> subsystemEntry : subsystemGroupMap.entrySet()) {
                Long subsystemId = subsystemEntry.getKey();
                if (subsystemId == -1L) {
                    continue;
                }
                BWaveSatelliteSubsystem subsystem = subsystemMap.get(subsystemId);
                if (subsystem == null) {
                    continue;
                }

                SfWaveDictVO subsystemDict = new SfWaveDictVO();
                subsystemDict.setLabel(subsystem.getSubsystemName());
                subsystemDict.setValue(subsystem.getSubsystemName());

                // 构建该分系统下的设备列表
                List<SfWaveDictVO> deviceList = subsystemEntry.getValue().stream()
                        .map(msd -> {
                            BWaveSatelliteDevice device = deviceMap.get(msd.getDeviceId());
                            if (device != null) {
                            SfWaveDictVO deviceDict = new SfWaveDictVO();
                            deviceDict.setLabel(device.getDeviceName());
                            deviceDict.setValue(device.getDeviceName());
                                return deviceDict;
                            }
                            return null;
                        })
                        .filter(dict -> dict != null)
                        .collect(Collectors.toMap(SfWaveDictVO::getValue, Function.identity(), (v1, v2) -> v1))  // 去重
                        .values().stream()
                        .collect(Collectors.toList());

                subsystemDict.setChildren(deviceList);
                subsystemList.add(subsystemDict);
            }

            modelDict.setChildren(subsystemList);
            dictList.add(modelDict);
        }

        return CommonResponse.success(dictList);
    }

    /**
     * 批量导入型号分系统设备Excel并保存到数据库
     * Excel第一列为型号名称,表格包含型号、序号、分系统/设备、产品代号、数量、设备状态等列
     */
    @PostMapping("/importExcel")
    @SatPermission(apiDesc = "批量导入型号分系统设备Excel")
    public CommonResponse<?> importExcel(@RequestParam("file") MultipartFile file) {
        try (InputStream inputStream = file.getInputStream();
             ExcelReader reader = ExcelUtil.getReader(inputStream)) {

            // 读取Excel数据
            reader.addHeaderAlias("型号", "modelName");
            reader.addHeaderAlias("序号", "sequenceNumber");
            reader.addHeaderAlias("分系统/设备", "name");
            reader.addHeaderAlias("产品代号", "productCode");
            reader.addHeaderAlias("数量（台/套）", "quantity");
            reader.addHeaderAlias("设备状态", "status");
            reader.setSheet(0);
            List<ModelSubsystemDeviceImportDTO> dataList = reader.readAll(ModelSubsystemDeviceImportDTO.class);

            if (CollectionUtil.isEmpty(dataList)) {
                return CommonResponse.error("导入的Excel数据为空");
            }

            // 从第一行读取型号名称
            String modelName = dataList.get(0).getModelName();
            if (StrUtil.isBlank(modelName)) {
                return CommonResponse.error("第2行（首行数据）型号名称不能为空");
            }
            modelName = modelName.trim();

            // 校验所有行的型号名称是否一致
            List<String> inconsistentRows = new ArrayList<>();
            for (int i = 0; i < dataList.size(); i++) {
                ModelSubsystemDeviceImportDTO dto = dataList.get(i);
                String rowModelName = dto.getModelName();
                if (StrUtil.isBlank(rowModelName)) {
                    inconsistentRows.add("第" + (i + 2) + "行型号名称为空");
                } else if (!modelName.equals(rowModelName.trim())) {
                    inconsistentRows.add("第" + (i + 2) + "行型号名称[" + rowModelName.trim() + "]与首行型号名称[" + modelName + "]不一致");
                }
            }
            
            if (CollectionUtil.isNotEmpty(inconsistentRows)) {
                String errorMsg = String.join("\n", inconsistentRows);
                return CommonResponse.error("型号名称校验失败:\n" + errorMsg);
            }

            // 查询或创建型号
            Long loginId = SpaceFusionStpUtil.getLoginId();
            LocalDateTime now = LocalDateTime.now();
            
            BWaveModel model = bWaveModelService.lambdaQuery()
                    .eq(BWaveModel::getModelName, modelName)
                    .eq(BWaveModel::getDelFlag, false)
                    .one();
            
            if (model == null) {
                // 创建新型号
                model = new BWaveModel();
                model.setModelName(modelName);
                model.setModelCode(modelName); // 使用名称作为编码
                model.setCreateBy(loginId);
                model.setUpdateBy(loginId);
                model.setCreateAt(now);
                model.setUpdateAt(now);
                model.setDelFlag(false);
                bWaveModelService.save(model);
                log.info("创建新型号: {}, ID: {}", modelName, model.getId());
            }

            // 存储分系统信息，用于后续设备关联
            Map<Integer, SubsystemContext> subsystemContextMap = new HashMap<>();
            int rowNum = 2; // Excel首行为表头
            int successCount = 0;
            List<String> errorMessages = new ArrayList<>();
            SubsystemContext currentSubsystem = null;
            
            for (ModelSubsystemDeviceImportDTO dto : dataList) {
                try {
                    // 校验数据
                    if (StrUtil.isBlank(dto.getSequenceNumber())) {
                        errorMessages.add("第" + rowNum + "行: 序号不能为空");
                        rowNum++;
                        continue;
                    }
                    if (StrUtil.isBlank(dto.getName())) {
                        errorMessages.add("第" + rowNum + "行: 分系统/设备名称不能为空");
                        rowNum++;
                        continue;
                    }
                    if (StrUtil.isBlank(dto.getProductCode())) {
                        errorMessages.add("第" + rowNum + "行: 产品代号不能为空");
                        rowNum++;
                        continue;
                    }

                    String sequenceNumber = dto.getSequenceNumber().trim();
                    String name = dto.getName().trim();
                    String productCode = dto.getProductCode().trim();
                    
                    // 判断是分系统还是设备
                    if (isChineseNumber(sequenceNumber)) {
                        // 处理分系统行
                        int subsystemIndex = chineseNumberToInt(sequenceNumber);
                        
                        // 查询或创建分系统
                        BWaveSatelliteSubsystem subsystem = bWaveSatelliteSubsystemService.lambdaQuery()
                                .eq(BWaveSatelliteSubsystem::getSubsystemCode, productCode)
                                .eq(BWaveSatelliteSubsystem::getDelFlag, false)
                                .one();
                        
                        if (subsystem == null) {
                            // 创建新分系统
                            subsystem = new BWaveSatelliteSubsystem();
                            subsystem.setSubsystemCode(productCode);
                            subsystem.setSubsystemName(name);
                            subsystem.setCreateBy(loginId);
                            subsystem.setUpdateBy(loginId);
                            subsystem.setCreateAt(now);
                            subsystem.setUpdateAt(now);
                            subsystem.setDelFlag(false);
                            bWaveSatelliteSubsystemService.save(subsystem);
                            log.info("创建新分系统: {}, 代号: {}, ID: {}", name, productCode, subsystem.getId());
                        }

                        // 查询或创建型号分系统关联
                        RWaveModelSubsystem modelSubsystem = rWaveModelSubsystemService.lambdaQuery()
                                .eq(RWaveModelSubsystem::getModelId, model.getId())
                                .eq(RWaveModelSubsystem::getSubsystemId, subsystem.getId())
                                .eq(RWaveModelSubsystem::getDelFlag, false)
                                .one();
                        
                        if (modelSubsystem == null) {
                            // 创建型号分系统关联
                            modelSubsystem = new RWaveModelSubsystem();
                            modelSubsystem.setModelId(model.getId());
                            modelSubsystem.setSubsystemId(subsystem.getId());
                            modelSubsystem.setCreateBy(loginId);
                            modelSubsystem.setUpdateBy(loginId);
                            modelSubsystem.setCreateAt(now);
                            modelSubsystem.setUpdateAt(now);
                            modelSubsystem.setDelFlag(false);
                            rWaveModelSubsystemService.save(modelSubsystem);
                            log.info("创建型号分系统关联 - 型号: {}, 分系统: {}, 关联ID: {}", 
                                    modelName, name, modelSubsystem.getId());
                        }

                        // 保存分系统上下文
                        currentSubsystem = new SubsystemContext();
                        currentSubsystem.setSubsystemIndex(subsystemIndex);
                        currentSubsystem.setSubsystem(subsystem);
                        currentSubsystem.setModelSubsystem(modelSubsystem);
                        subsystemContextMap.put(subsystemIndex, currentSubsystem);
                        
                        successCount++;
                        log.info("第{}行导入成功(分系统) - 型号: {}, 分系统: {}", rowNum, modelName, name);
                        
                    } else if (isDeviceNumber(sequenceNumber)) {
                        // 处理设备行
                        String[] parts = sequenceNumber.split("\\.");
                        int subsystemIndex = Integer.parseInt(parts[0]);
                        
                        // 获取所属分系统
                        SubsystemContext subsystemContext = subsystemContextMap.get(subsystemIndex);
                        if (subsystemContext == null) {
                            errorMessages.add("第" + rowNum + "行: 设备所属的分系统[序号:" + subsystemIndex + "]未找到");
                            rowNum++;
                            continue;
                        }

                        // 校验数量
                        if (StrUtil.isBlank(dto.getQuantity())) {
                            errorMessages.add("第" + rowNum + "行: 设备数量不能为空");
                            rowNum++;
                            continue;
                        }
                        Integer quantity;
                        try {
                            // 提取数字部分
                            String quantityStr = dto.getQuantity().trim().replaceAll("[^0-9]", "");
                            quantity = Integer.parseInt(quantityStr);
                        } catch (NumberFormatException e) {
                            errorMessages.add("第" + rowNum + "行: 设备数量格式错误");
                            rowNum++;
                            continue;
                        }

                        // 解析设备状态
                        SatelliteDeviceStatusEnum status = null;
                        if (StrUtil.isNotBlank(dto.getStatus())) {
                            String statusStr = dto.getStatus().trim();
                            if (!SatelliteDeviceStatusEnum.isValidCode(statusStr)) {
                                errorMessages.add("第" + rowNum + "行: 设备状态[" + statusStr + "]无效，有效值为: A, B, C, D, E-A, E-B, E-C, E-D");
                                rowNum++;
                                continue;
                            }
                            status = SatelliteDeviceStatusEnum.fromCode(statusStr);
                        }

                        // 查询或创建设备
                        BWaveSatelliteDevice device = bWaveSatelliteDeviceService.lambdaQuery()
                                .eq(BWaveSatelliteDevice::getDeviceCode, productCode)
                                .eq(BWaveSatelliteDevice::getDelFlag, false)
                                .one();
                        
                        if (device == null) {
                            // 创建新设备
                            device = new BWaveSatelliteDevice();
                            device.setDeviceCode(productCode);
                            device.setDeviceName(name);
                            device.setCreateBy(loginId);
                            device.setUpdateBy(loginId);
                            device.setCreateAt(now);
                            device.setUpdateAt(now);
                            device.setDelFlag(false);
                            bWaveSatelliteDeviceService.save(device);
                            log.info("创建新设备: {}, 代号: {}, ID: {}", name, productCode, device.getId());
                        }

                        // 检查型号分系统设备关联是否已存在
                        RWaveModelSubsystemDevice existingDevice = rWaveModelSubsystemDeviceService.lambdaQuery()
                                .eq(RWaveModelSubsystemDevice::getModelSubsystemId, subsystemContext.getModelSubsystem().getId())
                                .eq(RWaveModelSubsystemDevice::getDeviceId, device.getId())
                                .eq(RWaveModelSubsystemDevice::getDelFlag, false)
                                .one();
                        
                        if (existingDevice != null) {
                            log.info("第{}行: 型号[{}]分系统[{}]设备[{}]关联已存在,跳过", 
                                    rowNum, modelName, subsystemContext.getSubsystem().getSubsystemName(), name);
                            rowNum++;
                            continue;
                        }

                        // 创建型号分系统设备关联
                        RWaveModelSubsystemDevice modelSubsystemDevice = new RWaveModelSubsystemDevice();
                        modelSubsystemDevice.setModelSubsystemId(subsystemContext.getModelSubsystem().getId());
                        modelSubsystemDevice.setDeviceId(device.getId());
                        modelSubsystemDevice.setQuantity(quantity);
                        modelSubsystemDevice.setStatus(status);
                        modelSubsystemDevice.setCreateBy(loginId);
                        modelSubsystemDevice.setUpdateBy(loginId);
                        modelSubsystemDevice.setCreateAt(now);
                        modelSubsystemDevice.setUpdateAt(now);
                        modelSubsystemDevice.setDelFlag(false);
                        rWaveModelSubsystemDeviceService.save(modelSubsystemDevice);
                        
                        successCount++;
                        log.info("第{}行导入成功(设备) - 型号: {}, 分系统: {}, 设备: {}, 数量: {}, 状态: {}", 
                                rowNum, modelName, subsystemContext.getSubsystem().getSubsystemName(), 
                                name, quantity, status != null ? status.getCode() : "无");
                        
                    } else {
                        errorMessages.add("第" + rowNum + "行: 序号格式错误，应为中文数字(如：一、二、三)或数字格式(如：1.1、1.2)");
                    }
                    
                } catch (Exception e) {
                    log.error("第{}行数据处理异常", rowNum, e);
                    errorMessages.add("第" + rowNum + "行: 数据处理异常 - " + e.getMessage());
                }
                
                rowNum++;
            }

            // 返回结果
            if (CollectionUtil.isNotEmpty(errorMessages)) {
                String errorMsg = String.join("\n", errorMessages);
                return CommonResponse.error("导入完成,成功" + successCount + "条,失败" + errorMessages.size() + "条:\n" + errorMsg);
            }
            
            return CommonResponse.success("导入成功,共导入" + successCount + "条数据");

        } catch (IOException e) {
            log.error("文件读取失败", e);
            return CommonResponse.error("文件读取失败: " + e.getMessage());
        } catch (Exception e) {
            log.error("数据处理异常", e);
            return CommonResponse.error("数据处理失败: " + e.getMessage());
        }
    }

    /**
     * 判断是否为中文数字
     */
    private boolean isChineseNumber(String str) {
        return str.matches("[一二三四五六七八九十百千万]+");
    }

    /**
     * 判断是否为设备序号（数字.数字格式）
     */
    private boolean isDeviceNumber(String str) {
        return str.matches("\\d+\\.\\d+");
    }

    /**
     * 将中文数字转换为阿拉伯数字
     */
    private int chineseNumberToInt(String chineseNumber) {
        Map<Character, Integer> chineseMap = new HashMap<>();
        chineseMap.put('一', 1);
        chineseMap.put('二', 2);
        chineseMap.put('三', 3);
        chineseMap.put('四', 4);
        chineseMap.put('五', 5);
        chineseMap.put('六', 6);
        chineseMap.put('七', 7);
        chineseMap.put('八', 8);
        chineseMap.put('九', 9);
        chineseMap.put('十', 10);
        
        if (chineseNumber.length() == 1) {
            return chineseMap.getOrDefault(chineseNumber.charAt(0), 0);
        }
        
        // 处理十几的情况，如：十一、十二
        if (chineseNumber.startsWith("十")) {
            if (chineseNumber.length() == 1) {
                return 10;
            }
            return 10 + chineseMap.getOrDefault(chineseNumber.charAt(1), 0);
        }
        
        // 处理几十的情况，如：二十、三十
        if (chineseNumber.endsWith("十")) {
            return chineseMap.getOrDefault(chineseNumber.charAt(0), 0) * 10;
        }
        
        // 处理几十几的情况，如：二十一、三十二
        if (chineseNumber.contains("十")) {
            String[] parts = chineseNumber.split("十");
            int tens = chineseMap.getOrDefault(parts[0].charAt(0), 0) * 10;
            int ones = parts.length > 1 ? chineseMap.getOrDefault(parts[1].charAt(0), 0) : 0;
            return tens + ones;
        }
        
        return 0;
    }

    /**
     * 分系统上下文，用于存储分系统信息和关联关系
     */
    private static class SubsystemContext {
        @SuppressWarnings("unused")
        private int subsystemIndex;
        private BWaveSatelliteSubsystem subsystem;
        private RWaveModelSubsystem modelSubsystem;

        public void setSubsystemIndex(int subsystemIndex) {
            this.subsystemIndex = subsystemIndex;
        }

        public BWaveSatelliteSubsystem getSubsystem() {
            return subsystem;
        }

        public void setSubsystem(BWaveSatelliteSubsystem subsystem) {
            this.subsystem = subsystem;
        }

        public RWaveModelSubsystem getModelSubsystem() {
            return modelSubsystem;
        }

        public void setModelSubsystem(RWaveModelSubsystem modelSubsystem) {
            this.modelSubsystem = modelSubsystem;
        }
    }
}