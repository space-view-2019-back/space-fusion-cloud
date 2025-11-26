package com.sf.quality.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.wave.SfWaveDictVO;
import com.sf.quality.model.entity.BWaveModel;
import com.sf.quality.model.entity.BWaveSatelliteSubsystem;
import com.sf.quality.model.dto.WaveModelSubsystemCreateDTO;
import com.sf.quality.model.dto.WaveModelSubsystemQueryDTO;
import com.sf.quality.model.dto.WaveModelSubsystemUpdateDTO;
import com.sf.quality.model.entity.RWaveModelSubsystem;
import com.sf.quality.model.vo.RWaveModelSubsystemVO;
import com.sf.quality.service.IBWaveModelService;
import com.sf.quality.service.IBWaveSatelliteSubsystemService;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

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
    private final IBWaveModelService bWaveModelService;
    private final IBWaveSatelliteSubsystemService bWaveSatelliteSubsystemService;

    /**
     * 分页查询型号分系统关联列表
     */
    @PostMapping("/page")
    @SatPermission(apiDesc = "分页查询型号分系统关联列表")
    public CommonResponse<IPage<RWaveModelSubsystemVO>> page(@RequestBody @Valid WaveModelSubsystemQueryDTO queryDTO) {
        LambdaQueryWrapper<RWaveModelSubsystem> queryWrapper = new LambdaQueryWrapper<>();

        // 按型号名称模糊筛选
        if (queryDTO.getModelName() != null && !queryDTO.getModelName().isBlank()) {
            List<BWaveModel> models = bWaveModelService.list(new LambdaQueryWrapper<BWaveModel>()
                    .like(BWaveModel::getModelName, queryDTO.getModelName()));
            Set<Long> modelIdsByName = models.stream().map(BWaveModel::getId).collect(Collectors.toSet());
            if (modelIdsByName.isEmpty()) {
                return CommonResponse.success(new Page<RWaveModelSubsystemVO>(queryDTO.getCurrent(), queryDTO.getSize(), 0));
            }
            queryWrapper.in(RWaveModelSubsystem::getModelId, modelIdsByName);
        }
        // 按分系统名称模糊筛选
        if (queryDTO.getSubsystemName() != null && !queryDTO.getSubsystemName().isBlank()) {
            List<BWaveSatelliteSubsystem> subsystems = bWaveSatelliteSubsystemService.list(new LambdaQueryWrapper<BWaveSatelliteSubsystem>()
                    .like(BWaveSatelliteSubsystem::getSubsystemName, queryDTO.getSubsystemName()));
            Set<Long> subsystemIdsByName = subsystems.stream().map(BWaveSatelliteSubsystem::getId).collect(Collectors.toSet());
            if (subsystemIdsByName.isEmpty()) {
                return CommonResponse.success(new Page<RWaveModelSubsystemVO>(queryDTO.getCurrent(), queryDTO.getSize(), 0));
            }
            queryWrapper.in(RWaveModelSubsystem::getSubsystemId, subsystemIdsByName);
        }

        queryWrapper.eq(queryDTO.getModelId() != null, RWaveModelSubsystem::getModelId, queryDTO.getModelId())
                .eq(queryDTO.getSubsystemId() != null, RWaveModelSubsystem::getSubsystemId, queryDTO.getSubsystemId())
                .eq(RWaveModelSubsystem::getDelFlag, false)
                .orderByDesc(RWaveModelSubsystem::getCreateAt);

        IPage<RWaveModelSubsystem> modelSubsystemPage = rWaveModelSubsystemService.page(queryDTO, queryWrapper);

        // 预取扩展字段所需数据（批量避免 N+1）
        Set<Long> modelIds = modelSubsystemPage.getRecords().stream().map(RWaveModelSubsystem::getModelId).collect(Collectors.toSet());
        Set<Long> subsystemIds = modelSubsystemPage.getRecords().stream().map(RWaveModelSubsystem::getSubsystemId).collect(Collectors.toSet());
        Map<Long, BWaveModel> modelMap = modelIds.isEmpty() ? Map.of() :
                bWaveModelService.listByIds(modelIds).stream().collect(Collectors.toMap(BWaveModel::getId, Function.identity()));
        Map<Long, BWaveSatelliteSubsystem> subsystemMap = subsystemIds.isEmpty() ? Map.of() :
                bWaveSatelliteSubsystemService.listByIds(subsystemIds).stream().collect(Collectors.toMap(BWaveSatelliteSubsystem::getId, Function.identity()));

        // 转换为VO
        IPage<RWaveModelSubsystemVO> voPage = modelSubsystemPage.convert(modelSubsystem -> {
            RWaveModelSubsystemVO vo = new RWaveModelSubsystemVO();
            BeanUtils.copyProperties(modelSubsystem, vo);
            BWaveModel model = modelMap.get(modelSubsystem.getModelId());
            if (model != null) {
                vo.setModelCode(model.getModelCode());
                vo.setModelName(model.getModelName());
            }
            BWaveSatelliteSubsystem subsystem = subsystemMap.get(modelSubsystem.getSubsystemId());
            if (subsystem != null) {
                vo.setSubsystemCode(subsystem.getSubsystemCode());
                vo.setSubsystemName(subsystem.getSubsystemName());
            }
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

        // 批量预取扩展字段数据
        Set<Long> modelIds = modelSubsystems.stream().map(RWaveModelSubsystem::getModelId).collect(Collectors.toSet());
        Set<Long> subsystemIds = modelSubsystems.stream().map(RWaveModelSubsystem::getSubsystemId).collect(Collectors.toSet());
        Map<Long, BWaveModel> modelMap = modelIds.isEmpty() ? Map.of() :
                bWaveModelService.listByIds(modelIds).stream().collect(Collectors.toMap(BWaveModel::getId, Function.identity()));
        Map<Long, BWaveSatelliteSubsystem> subsystemMap = subsystemIds.isEmpty() ? Map.of() :
                bWaveSatelliteSubsystemService.listByIds(subsystemIds).stream().collect(Collectors.toMap(BWaveSatelliteSubsystem::getId, Function.identity()));

        List<RWaveModelSubsystemVO> voList = modelSubsystems.stream().map(modelSubsystem -> {
            RWaveModelSubsystemVO vo = new RWaveModelSubsystemVO();
            BeanUtils.copyProperties(modelSubsystem, vo);
            BWaveModel model = modelMap.get(modelSubsystem.getModelId());
            if (model != null) {
                vo.setModelCode(model.getModelCode());
                vo.setModelName(model.getModelName());
            }
            BWaveSatelliteSubsystem subsystem = subsystemMap.get(modelSubsystem.getSubsystemId());
            if (subsystem != null) {
                vo.setSubsystemCode(subsystem.getSubsystemCode());
                vo.setSubsystemName(subsystem.getSubsystemName());
            }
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

        // 批量预取扩展字段数据
        Set<Long> modelIds = modelSubsystems.stream().map(RWaveModelSubsystem::getModelId).collect(Collectors.toSet());
        Set<Long> subsystemIds = modelSubsystems.stream().map(RWaveModelSubsystem::getSubsystemId).collect(Collectors.toSet());
        Map<Long, BWaveModel> modelMap = modelIds.isEmpty() ? Map.of() :
                bWaveModelService.listByIds(modelIds).stream().collect(Collectors.toMap(BWaveModel::getId, Function.identity()));
        Map<Long, BWaveSatelliteSubsystem> subsystemMap = subsystemIds.isEmpty() ? Map.of() :
                bWaveSatelliteSubsystemService.listByIds(subsystemIds).stream().collect(Collectors.toMap(BWaveSatelliteSubsystem::getId, Function.identity()));

        List<RWaveModelSubsystemVO> voList = modelSubsystems.stream().map(modelSubsystem -> {
            RWaveModelSubsystemVO vo = new RWaveModelSubsystemVO();
            BeanUtils.copyProperties(modelSubsystem, vo);
            BWaveModel model = modelMap.get(modelSubsystem.getModelId());
            if (model != null) {
                vo.setModelCode(model.getModelCode());
                vo.setModelName(model.getModelName());
            }
            BWaveSatelliteSubsystem subsystem = subsystemMap.get(modelSubsystem.getSubsystemId());
            if (subsystem != null) {
                vo.setSubsystemCode(subsystem.getSubsystemCode());
                vo.setSubsystemName(subsystem.getSubsystemName());
            }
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
        BWaveModel model = bWaveModelService.getById(modelSubsystem.getModelId());
        if (model != null) {
            vo.setModelCode(model.getModelCode());
            vo.setModelName(model.getModelName());
        }
        BWaveSatelliteSubsystem subsystem = bWaveSatelliteSubsystemService.getById(modelSubsystem.getSubsystemId());
        if (subsystem != null) {
            vo.setSubsystemCode(subsystem.getSubsystemCode());
            vo.setSubsystemName(subsystem.getSubsystemName());
        }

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

    /**
     * 获取型号分系统字典列表
     * 第一层是型号，children是该型号下的分系统
     */
    @PostMapping("/dict/list")
    @SatPermission(apiDesc = "获取型号分系统字典列表")
    public CommonResponse<List<SfWaveDictVO>> dictList() {
        // 查询所有型号分系统关联
        LambdaQueryWrapper<RWaveModelSubsystem> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(RWaveModelSubsystem::getDelFlag, false)
                .orderByDesc(RWaveModelSubsystem::getCreateAt);
        List<RWaveModelSubsystem> modelSubsystems = rWaveModelSubsystemService.list(queryWrapper);

        // 批量查询型号和分系统信息
        Set<Long> modelIds = modelSubsystems.stream().map(RWaveModelSubsystem::getModelId).collect(Collectors.toSet());
        Set<Long> subsystemIds = modelSubsystems.stream().map(RWaveModelSubsystem::getSubsystemId).collect(Collectors.toSet());
        
        Map<Long, BWaveModel> modelMap = modelIds.isEmpty() ? Map.of() :
                bWaveModelService.listByIds(modelIds).stream().collect(Collectors.toMap(BWaveModel::getId, Function.identity()));
        Map<Long, BWaveSatelliteSubsystem> subsystemMap = subsystemIds.isEmpty() ? Map.of() :
                bWaveSatelliteSubsystemService.listByIds(subsystemIds).stream().collect(Collectors.toMap(BWaveSatelliteSubsystem::getId, Function.identity()));

        // 按型号分组
        Map<Long, List<RWaveModelSubsystem>> modelGroupMap = modelSubsystems.stream()
                .collect(Collectors.groupingBy(RWaveModelSubsystem::getModelId));

        // 构建字典树
        List<SfWaveDictVO> dictList = new ArrayList<>();
        for (Map.Entry<Long, List<RWaveModelSubsystem>> entry : modelGroupMap.entrySet()) {
            Long modelId = entry.getKey();
            BWaveModel model = modelMap.get(modelId);
            if (model == null) {
                continue;
            }

            SfWaveDictVO modelDict = new SfWaveDictVO();
            modelDict.setLabel(model.getModelName());
            modelDict.setValue(model.getModelName());

            // 构建该型号下的分系统列表
            List<SfWaveDictVO> subsystemList = entry.getValue().stream()
                    .map(ms -> {
                        BWaveSatelliteSubsystem subsystem = subsystemMap.get(ms.getSubsystemId());
                        if (subsystem != null) {
                            SfWaveDictVO subsystemDict = new SfWaveDictVO();
                            subsystemDict.setLabel(subsystem.getSubsystemName());
                            subsystemDict.setValue(subsystem.getSubsystemName());
                            return subsystemDict;
                        }
                        return null;
                    })
                    .filter(dict -> dict != null)
                    .collect(Collectors.toList());

            modelDict.setChildren(subsystemList);
            dictList.add(modelDict);
        }

        return CommonResponse.success(dictList);
    }
}