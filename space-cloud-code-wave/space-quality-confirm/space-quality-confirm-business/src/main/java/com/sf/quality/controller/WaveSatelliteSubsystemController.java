package com.sf.quality.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.wave.SfWaveDictVO;
import com.sf.quality.model.dto.WaveSatelliteSubsystemCreateDTO;
import com.sf.quality.model.dto.WaveSatelliteSubsystemQueryDTO;
import com.sf.quality.model.dto.WaveSatelliteSubsystemUpdateDTO;
import com.sf.quality.model.entity.BWaveSatelliteSubsystem;
import com.sf.quality.model.entity.RWaveModelSubsystem;
import com.sf.quality.model.vo.BWaveSatelliteSubsystemVO;
import com.sf.quality.service.IBWaveSatelliteSubsystemService;
import com.sf.quality.service.IRWaveModelSubsystemService;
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
 * 卫星分系统管理控制器
 *
 * @author Wh
 * @since 2025-10-24
 */
@Slf4j
@RestController
@RequestMapping("/wave/satellite/subsystem")
@RequiredArgsConstructor
@SatPermission(apiDesc = "卫星分系统管理控制器")
public class WaveSatelliteSubsystemController {

    private final IBWaveSatelliteSubsystemService bWaveSatelliteSubsystemService;
    private final IRWaveModelSubsystemService rWaveModelSubsystemService;

    /**
     * 分页查询卫星分系统列表
     */
    @PostMapping("/page")
    @SatPermission(apiDesc = "分页查询卫星分系统列表")
    public CommonResponse<IPage<BWaveSatelliteSubsystemVO>> page(@RequestBody @Valid WaveSatelliteSubsystemQueryDTO queryDTO) {
        LambdaQueryWrapper<BWaveSatelliteSubsystem> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.like(StringUtils.hasText(queryDTO.getSubsystemCode()), BWaveSatelliteSubsystem::getSubsystemCode, queryDTO.getSubsystemCode())
                .like(StringUtils.hasText(queryDTO.getSubsystemName()), BWaveSatelliteSubsystem::getSubsystemName, queryDTO.getSubsystemName())
                .eq(BWaveSatelliteSubsystem::getDelFlag, false)
                .orderByDesc(BWaveSatelliteSubsystem::getCreateAt);

        IPage<BWaveSatelliteSubsystem> subsystemPage = bWaveSatelliteSubsystemService.page(queryDTO, queryWrapper);
        
        // 转换为VO
        IPage<BWaveSatelliteSubsystemVO> voPage = subsystemPage.convert(subsystem -> {
            BWaveSatelliteSubsystemVO vo = new BWaveSatelliteSubsystemVO();
            BeanUtils.copyProperties(subsystem, vo);
            return vo;
        });

        return CommonResponse.success(voPage);
    }

    /**
     * 获取所有卫星分系统列表
     */
    @PostMapping("/list")
    @SatPermission(apiDesc = "获取所有卫星分系统列表")
    public CommonResponse<List<BWaveSatelliteSubsystemVO>> list(@RequestBody @Valid WaveSatelliteSubsystemQueryDTO queryDTO) {
        LambdaQueryWrapper<BWaveSatelliteSubsystem> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.like(StringUtils.hasText(queryDTO.getSubsystemCode()), BWaveSatelliteSubsystem::getSubsystemCode, queryDTO.getSubsystemCode())
                .like(StringUtils.hasText(queryDTO.getSubsystemName()), BWaveSatelliteSubsystem::getSubsystemName, queryDTO.getSubsystemName())
                .eq(BWaveSatelliteSubsystem::getDelFlag, false)
                .orderByDesc(BWaveSatelliteSubsystem::getCreateAt);

        List<BWaveSatelliteSubsystem> subsystems = bWaveSatelliteSubsystemService.list(queryWrapper);
        
        List<BWaveSatelliteSubsystemVO> voList = subsystems.stream().map(subsystem -> {
            BWaveSatelliteSubsystemVO vo = new BWaveSatelliteSubsystemVO();
            BeanUtils.copyProperties(subsystem, vo);
            return vo;
        }).toList();

        return CommonResponse.success(voList);
    }

    /**
     * 根据ID查询卫星分系统详情
     */
    @PostMapping("/getById")
    @SatPermission(apiDesc = "根据ID查询卫星分系统详情")
    public CommonResponse<BWaveSatelliteSubsystemVO> getById(@RequestParam Long id) {
        BWaveSatelliteSubsystem subsystem = bWaveSatelliteSubsystemService.getById(id);
        if (subsystem == null || Boolean.TRUE.equals(subsystem.getDelFlag())) {
            throw new InvalidParamException("卫星分系统不存在");
        }

        BWaveSatelliteSubsystemVO vo = new BWaveSatelliteSubsystemVO();
        BeanUtils.copyProperties(subsystem, vo);

        return CommonResponse.success(vo);
    }

    /**
     * 新增卫星分系统
     */
    @PostMapping("/save")
    @SatPermission(apiDesc = "新增卫星分系统")
    public CommonResponse<Boolean> save(@Valid @RequestBody WaveSatelliteSubsystemCreateDTO createDTO) {
        // 检查分系统代字是否已存在
        LambdaQueryWrapper<BWaveSatelliteSubsystem> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BWaveSatelliteSubsystem::getSubsystemCode, createDTO.getSubsystemCode())
                .eq(BWaveSatelliteSubsystem::getDelFlag, false);
        BWaveSatelliteSubsystem existingSubsystem = bWaveSatelliteSubsystemService.getOne(queryWrapper);
        if (existingSubsystem != null) {
            throw new InvalidParamException("分系统代字已存在");
        }

        BWaveSatelliteSubsystem subsystem = new BWaveSatelliteSubsystem();
        BeanUtils.copyProperties(createDTO, subsystem);
        subsystem.setDelFlag(false);
        boolean result = bWaveSatelliteSubsystemService.save(subsystem);
        return CommonResponse.success(result);
    }

    /**
     * 更新卫星分系统
     */
    @PostMapping("/update")
    @SatPermission(apiDesc = "更新卫星分系统")
    public CommonResponse<Boolean> update(@Valid @RequestBody WaveSatelliteSubsystemUpdateDTO updateDTO) {
        // 检查卫星分系统是否存在
        BWaveSatelliteSubsystem existingSubsystem = bWaveSatelliteSubsystemService.getById(updateDTO.getId());
        if (existingSubsystem == null || Boolean.TRUE.equals(existingSubsystem.getDelFlag())) {
            throw new InvalidParamException("卫星分系统不存在");
        }

        // 检查分系统代字是否与其他记录重复
        LambdaQueryWrapper<BWaveSatelliteSubsystem> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BWaveSatelliteSubsystem::getSubsystemCode, updateDTO.getSubsystemCode())
                .ne(BWaveSatelliteSubsystem::getId, updateDTO.getId())
                .eq(BWaveSatelliteSubsystem::getDelFlag, false);
        BWaveSatelliteSubsystem duplicateSubsystem = bWaveSatelliteSubsystemService.getOne(queryWrapper);
        if (duplicateSubsystem != null) {
            throw new InvalidParamException("分系统代字已存在");
        }

        BWaveSatelliteSubsystem subsystem = new BWaveSatelliteSubsystem();
        BeanUtils.copyProperties(updateDTO, subsystem);
        boolean result = bWaveSatelliteSubsystemService.updateById(subsystem);
        return CommonResponse.success(result);
    }

    /**
     * 删除卫星分系统（逻辑删除）
     */
    @PostMapping("/delete")
    @SatPermission(apiDesc = "删除卫星分系统")
    public CommonResponse<Boolean> delete(@RequestParam Long id) {
        BWaveSatelliteSubsystem subsystem = bWaveSatelliteSubsystemService.getById(id);
        if (subsystem == null || Boolean.TRUE.equals(subsystem.getDelFlag())) {
            throw new InvalidParamException("卫星分系统不存在");
        }

        // 检查是否被型号分系统关联
        long modelSubsystemCount = rWaveModelSubsystemService.lambdaQuery()
                .eq(RWaveModelSubsystem::getSubsystemId, id)
                .eq(RWaveModelSubsystem::getDelFlag, false)
                .count();
        if (modelSubsystemCount > 0) {
            throw new InvalidParamException("该分系统已被型号分系统关联使用，无法删除");
        }

        subsystem.setDelFlag(true);
        boolean result = bWaveSatelliteSubsystemService.updateById(subsystem);
        return CommonResponse.success(result);
    }

    /**
     * 批量删除卫星分系统（逻辑删除）
     */
    @PostMapping("/batchDelete")
    @SatPermission(apiDesc = "批量删除卫星分系统")
    public CommonResponse<Boolean> batchDelete(@RequestBody List<Long> ids) {
        List<BWaveSatelliteSubsystem> subsystems = bWaveSatelliteSubsystemService.listByIds(ids);
        if (subsystems.isEmpty()) {
            throw new InvalidParamException("卫星分系统不存在");
        }

        // 检查是否被型号分系统关联
        long modelSubsystemCount = rWaveModelSubsystemService.lambdaQuery()
                .in(RWaveModelSubsystem::getSubsystemId, ids)
                .eq(RWaveModelSubsystem::getDelFlag, false)
                .count();
        if (modelSubsystemCount > 0) {
            throw new InvalidParamException("存在分系统已被型号分系统关联使用，无法删除");
        }

        subsystems.forEach(subsystem -> subsystem.setDelFlag(true));
        boolean result = bWaveSatelliteSubsystemService.updateBatchById(subsystems);
        return CommonResponse.success(result);
    }

    /**
     * 校验分系统代字唯一性
     */
    @PostMapping("/checkSubsystemCode")
    @SatPermission(apiDesc = "校验分系统代字唯一性")
    public CommonResponse<Boolean> checkSubsystemCode(@RequestParam String subsystemCode, @RequestParam(required = false) Long excludeId) {
        LambdaQueryWrapper<BWaveSatelliteSubsystem> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BWaveSatelliteSubsystem::getSubsystemCode, subsystemCode)
                .eq(BWaveSatelliteSubsystem::getDelFlag, false);
        if (excludeId != null) {
            queryWrapper.ne(BWaveSatelliteSubsystem::getId, excludeId);
        }
        
        BWaveSatelliteSubsystem existingSubsystem = bWaveSatelliteSubsystemService.getOne(queryWrapper);
        return CommonResponse.success(existingSubsystem == null);
    }

    /**
     * 获取卫星分系统字典列表
     */
    @PostMapping("/dict/list")
    @SatPermission(apiDesc = "获取卫星分系统字典列表")
    public CommonResponse<List<SfWaveDictVO>> dictList() {
        LambdaQueryWrapper<BWaveSatelliteSubsystem> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BWaveSatelliteSubsystem::getDelFlag, false)
                .orderByDesc(BWaveSatelliteSubsystem::getCreateAt);

        List<BWaveSatelliteSubsystem> subsystems = bWaveSatelliteSubsystemService.list(queryWrapper);
        
        List<SfWaveDictVO> dictList = subsystems.stream().map(subsystem -> {
            SfWaveDictVO dict = new SfWaveDictVO();
            dict.setLabel(subsystem.getSubsystemName());
            dict.setValue(subsystem.getSubsystemName());
            return dict;
        }).collect(Collectors.toList());

        return CommonResponse.success(dictList);
    }
}