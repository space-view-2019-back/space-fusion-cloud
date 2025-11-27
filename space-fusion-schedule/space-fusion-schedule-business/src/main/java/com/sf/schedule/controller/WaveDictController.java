package com.sf.schedule.controller;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.JacksonUtil;
import com.sf.schedule.model.dto.WaveDictCreateDTO;
import com.sf.schedule.model.dto.WaveDictQueryDTO;
import com.sf.schedule.model.dto.WaveDictUpdateDTO;
import com.sf.schedule.model.entity.BWaveDict;
import com.sf.schedule.model.vo.ReqUrlItemVO;
import com.sf.schedule.model.vo.WaveDictVO;
import com.sf.schedule.service.IBWaveDictService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Wave字典控制器
 * 提供Wave字典相关的API接口
 *
 * @author Wh
 * @since 2025-11-24
 */
@Slf4j
@RestController
@RequestMapping("/wave-dict")
@SatPermission(apiDesc = "Wave字典控制器")
@RequiredArgsConstructor
public class WaveDictController {

    private final IBWaveDictService waveDictService;

    /**
     * 新增Wave字典
     *
     * @param createDTO 新增数据
     * @return 新增后的ID
     */
    @SatPermission(apiDesc = "新增Wave字典")
    @PostMapping("/create")
    public CommonResponse<Long> create(@RequestBody @Valid WaveDictCreateDTO createDTO) {
        log.info("接收到Wave字典新增请求，systemId：{}", createDTO.getSystemId());

        BWaveDict entity = new BWaveDict();
        entity.setSystemId(createDTO.getSystemId());
        entity.setServicePath(createDTO.getServicePath());
        
        // 将reqUrlList转换为JSON字符串，如果为null则转换为空数组
        String reqUrlsJson = createDTO.getReqUrlList() == null ? "[]" : JacksonUtil.toJsonString(createDTO.getReqUrlList());
        entity.setReqUrls(reqUrlsJson);

        waveDictService.save(entity);
        
        log.info("Wave字典新增成功，ID：{}", entity.getId());
        return CommonResponse.success(entity.getId());
    }

    /**
     * 更新Wave字典
     *
     * @param updateDTO 更新数据
     * @return 更新结果
     */
    @SatPermission(apiDesc = "更新Wave字典")
    @PostMapping("/update")
    public CommonResponse<Boolean> update(@RequestBody @Valid WaveDictUpdateDTO updateDTO) {
        log.info("接收到Wave字典更新请求，ID：{}", updateDTO.getId());

        BWaveDict entity = waveDictService.getById(updateDTO.getId());
        if (entity == null) {
            log.warn("Wave字典不存在，ID：{}", updateDTO.getId());
            return CommonResponse.error("数据不存在");
        }

        entity.setSystemId(updateDTO.getSystemId());
        entity.setServicePath(updateDTO.getServicePath());
        
        // 将reqUrlList转换为JSON字符串，如果为null则转换为空数组
        String reqUrlsJson = updateDTO.getReqUrlList() == null ? "[]" : JacksonUtil.toJsonString(updateDTO.getReqUrlList());
        entity.setReqUrls(reqUrlsJson);

        boolean result = waveDictService.updateById(entity);
        
        log.info("Wave字典更新成功，ID：{}", updateDTO.getId());
        return CommonResponse.success(result);
    }

    /**
     * 删除Wave字典
     *
     * @param id 主键ID
     * @return 删除结果
     */
    @SatPermission(apiDesc = "删除Wave字典")
    @PostMapping("/delete")
    public CommonResponse<Boolean> delete(@RequestParam Long id) {
        log.info("接收到Wave字典删除请求，ID：{}", id);

        BWaveDict entity = waveDictService.getById(id);
        if (entity == null) {
            log.warn("Wave字典不存在，ID：{}", id);
            return CommonResponse.error("数据不存在");
        }

        boolean result = waveDictService.removeById(id);
        
        log.info("Wave字典删除成功，ID：{}", id);
        return CommonResponse.success(result);
    }

    /**
     * 根据ID查询Wave字典详情
     *
     * @param id 主键ID
     * @return Wave字典详情
     */
    @SatPermission(apiDesc = "查询Wave字典详情")
    @PostMapping("/detail")
    public CommonResponse<WaveDictVO> detail(@RequestParam Long id) {
        log.info("接收到Wave字典详情查询请求，ID：{}", id);

        BWaveDict entity = waveDictService.getById(id);
        if (entity == null) {
            log.warn("Wave字典不存在，ID：{}", id);
            return CommonResponse.error("数据不存在");
        }

        WaveDictVO vo = convertToVO(entity);
        
        return CommonResponse.success(vo);
    }

    /**
     * 分页查询Wave字典列表
     *
     * @param queryDTO 查询条件
     * @return 分页结果
     */
    @SatPermission(apiDesc = "分页查询Wave字典列表")
    @PostMapping("/page")
    public CommonResponse<Page<WaveDictVO>> page(@RequestBody WaveDictQueryDTO queryDTO) {
        log.info("接收到Wave字典分页查询请求，systemId：{}", queryDTO.getSystemId());

        // 构建查询条件
        LambdaQueryWrapper<BWaveDict> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(queryDTO.getId() != null, BWaveDict::getId, queryDTO.getId())
                    .eq(queryDTO.getSystemId() != null, BWaveDict::getSystemId, queryDTO.getSystemId())
                    .like(StrUtil.isNotBlank(queryDTO.getServicePath()), BWaveDict::getServicePath, queryDTO.getServicePath())
                    .orderByDesc(BWaveDict::getId);

        // 分页查询
        Page<BWaveDict> entityPage = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        waveDictService.page(entityPage, queryWrapper);

        // 转换为VO
        Page<WaveDictVO> voPage = new Page<>(entityPage.getCurrent(), entityPage.getSize(), entityPage.getTotal());
        List<WaveDictVO> voList = entityPage.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
        voPage.setRecords(voList);

        return CommonResponse.success(voPage);
    }

    /**
     * 查询所有Wave字典列表（不分页）
     *
     * @param queryDTO 查询条件
     * @return 列表结果
     */
    @SatPermission(apiDesc = "查询所有Wave字典列表")
    @PostMapping("/list")
    public CommonResponse<List<WaveDictVO>> list(@RequestBody WaveDictQueryDTO queryDTO) {
        log.info("接收到Wave字典列表查询请求，systemId：{}", queryDTO.getSystemId());

        // 构建查询条件
        LambdaQueryWrapper<BWaveDict> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(queryDTO.getId() != null, BWaveDict::getId, queryDTO.getId())
                    .eq(queryDTO.getSystemId() != null, BWaveDict::getSystemId, queryDTO.getSystemId())
                    .like(StrUtil.isNotBlank(queryDTO.getServicePath()), BWaveDict::getServicePath, queryDTO.getServicePath())
                    .orderByDesc(BWaveDict::getId);

        // 查询列表
        List<BWaveDict> entityList = waveDictService.list(queryWrapper);

        // 转换为VO
        List<WaveDictVO> voList = entityList.stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());

        return CommonResponse.success(voList);
    }

    /**
     * 将实体转换为VO
     *
     * @param entity 实体对象
     * @return VO对象
     */
    private WaveDictVO convertToVO(BWaveDict entity) {
        WaveDictVO vo = new WaveDictVO();
        vo.setId(entity.getId());
        vo.setSystemId(entity.getSystemId());
        vo.setServicePath(entity.getServicePath());
        
        // 将JSON字符串转换为List，如果为空则返回空数组
        List<ReqUrlItemVO> reqUrlList = StrUtil.isBlank(entity.getReqUrls())
                ? List.of() 
                : JacksonUtil.jsonToList(entity.getReqUrls(), ReqUrlItemVO.class);
        vo.setReqUrlList(reqUrlList);
        
        return vo;
    }
}

