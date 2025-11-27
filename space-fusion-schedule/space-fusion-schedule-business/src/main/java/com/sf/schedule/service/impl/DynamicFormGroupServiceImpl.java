package com.sf.schedule.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.sf.schedule.dao.mapper.BDynamicFormGroupMapper;
import com.sf.schedule.model.dto.CreateDynamicFormGroupDTO;
import com.sf.schedule.model.dto.DynamicFormGroupPageDTO;
import com.sf.schedule.model.dto.DynamicFormGroupSortReorderDTO;
import com.sf.schedule.model.dto.QueryGroupWithFormsDTO;
import com.sf.schedule.model.dto.UpdateDynamicFormGroupDTO;
import com.sf.schedule.model.entity.BDynamicFormGroup;
import com.sf.schedule.model.entity.DynamicFormMetadata;
import com.sf.schedule.model.vo.DynamicFormGroupVO;
import com.sf.schedule.model.vo.DynamicFormGroupWithFormsVO;
import com.sf.schedule.model.vo.DynamicFormMetadataInGroupVO;
import com.sf.schedule.service.DynamicFormGroupService;
import com.sf.schedule.service.IDynamicFormMetadataService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 动态表单分组Service实现类
 * 实现表单分组的具体业务逻辑
 *
 * @author CodeWave
 * @since 2024-01-01
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DynamicFormGroupServiceImpl extends ServiceImpl<BDynamicFormGroupMapper, BDynamicFormGroup> implements DynamicFormGroupService {

    private final BDynamicFormGroupMapper dynamicFormGroupMapper;
    private final IDynamicFormMetadataService dynamicFormMetadataService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createDynamicFormGroup(CreateDynamicFormGroupDTO dto) {
        log.info("开始创建动态表单分组: {}", dto.getGroupName());
        
        // 检查分组名称是否已存在
        if (checkGroupNameExists(dto.getGroupName(), null)) {
            throw new RuntimeException("分组名称已存在");
        }
        
        // 创建分组实体
        BDynamicFormGroup group = new BDynamicFormGroup();
        group.setGroupName(dto.getGroupName());
        group.setCreateBy(SpaceFusionStpUtil.getLoginId());
        group.setCreateTime(LocalDateTime.now());
        group.setSystemId(dto.getSystemId());
        group.setSort(dto.getSort());
        group.setDelFlag(0);
        
        // 保存到数据库
        int insert = dynamicFormGroupMapper.insert(group);
        if (insert <= 0) {
            throw new RuntimeException("分组创建失败");
        }

        log.info("动态表单分组创建成功，ID: {}", group.getId());
        return group.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateDynamicFormGroup(UpdateDynamicFormGroupDTO dto) {
        log.info("开始更新动态表单分组: ID={}, Name={}", dto.getId(), dto.getGroupName());
        
        // 检查分组是否存在
        BDynamicFormGroup existingGroup = dynamicFormGroupMapper.selectById(dto.getId());
        if (existingGroup == null || existingGroup.getDelFlag() == 1) {
            throw new RuntimeException("分组不存在");
        }
        
        // 检查分组名称是否已存在（排除当前分组）
        if (checkGroupNameExists(dto.getGroupName(), dto.getId())) {
            throw new RuntimeException("分组名称已存在");
        }
        
        // 更新分组信息
        existingGroup.setGroupName(dto.getGroupName());
        existingGroup.setUpdateBy(SpaceFusionStpUtil.getLoginId());
        existingGroup.setUpdateTime(LocalDateTime.now());
        existingGroup.setSort(dto.getSort());
        
        int result = dynamicFormGroupMapper.updateById(existingGroup);
        
        log.info("动态表单分组更新完成，结果: {}", result > 0);
        return result > 0;
    }

    @Override
    public IPage<DynamicFormGroupVO> getDynamicFormGroupList(DynamicFormGroupPageDTO dto) {
        log.info("分页查询动态表单分组列表: pageNum={}, pageSize={}, groupName={}", 
                dto.getPageNum(), dto.getPageSize(), dto.getGroupName());
        
        Page<BDynamicFormGroup> page = new Page<>(dto.getPageNum(), dto.getPageSize());
        
        LambdaQueryWrapper<BDynamicFormGroup> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BDynamicFormGroup::getSystemId, dto.getSystemId());
        queryWrapper.eq(BDynamicFormGroup::getDelFlag, 0);
        if (StringUtils.hasText(dto.getGroupName())) {
            queryWrapper.like(BDynamicFormGroup::getGroupName, dto.getGroupName());
        }
        queryWrapper.orderByAsc(BDynamicFormGroup::getCreateTime);
        
        IPage<BDynamicFormGroup> groupPage = dynamicFormGroupMapper.selectPage(page, queryWrapper);
        
        // 转换为VO
        IPage<DynamicFormGroupVO> result = new Page<>(groupPage.getCurrent(), groupPage.getSize(), groupPage.getTotal());
        List<DynamicFormGroupVO> voList = groupPage.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
        result.setRecords(voList);
        
        return result;
    }

    @Override
    public DynamicFormGroupVO getDynamicFormGroupDetail(Long id) {
        log.info("查询动态表单分组详情: ID={}", id);
        
        BDynamicFormGroup group = dynamicFormGroupMapper.selectById(id);
        if (group == null || group.getDelFlag() == 1) {
            return null;
        }
        
        return convertToVO(group);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteDynamicFormGroup(Long id) {
        log.info("删除动态表单分组: ID={}", id);
        
        // 检查分组是否存在
        BDynamicFormGroup group = dynamicFormGroupMapper.selectById(id);
        if (group == null || group.getDelFlag() == 1) {
            throw new RuntimeException("分组不存在");
        }

        // 检测是否有表单关联
        Long groupFormCount = dynamicFormMetadataService.lambdaQuery()
                .eq(DynamicFormMetadata::getGroupId, id)
                .eq(DynamicFormMetadata::getDelFlag, 0).count();
        if (groupFormCount > 0) {
            throw new RuntimeException("分组下有表单关联，请先解除关联");
        }

        // 逻辑删除
        group.setDelFlag(1);
        group.setUpdateBy(SpaceFusionStpUtil.getLoginId());
        group.setUpdateTime(LocalDateTime.now());
        
        int result = dynamicFormGroupMapper.updateById(group);
        
        log.info("动态表单分组删除完成，结果: {}", result > 0);
        return result > 0;
    }

    @Override
    public List<DynamicFormGroupVO> getAllDynamicFormGroups() {
        log.info("获取所有动态表单分组列表");
        
        LambdaQueryWrapper<BDynamicFormGroup> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BDynamicFormGroup::getDelFlag, 0);
        queryWrapper.orderByAsc(BDynamicFormGroup::getCreateTime);
        
        List<BDynamicFormGroup> groups = dynamicFormGroupMapper.selectList(queryWrapper);
        
        return groups.stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
    }

    @Override
    public boolean checkGroupNameExists(String groupName, Long excludeId) {
        if (!StringUtils.hasText(groupName)) {
            return false;
        }
        
        LambdaQueryWrapper<BDynamicFormGroup> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BDynamicFormGroup::getGroupName, groupName);
        queryWrapper.eq(BDynamicFormGroup::getDelFlag, 0);
        if (excludeId != null) {
            queryWrapper.ne(BDynamicFormGroup::getId, excludeId);
        }
        
        return dynamicFormGroupMapper.selectCount(queryWrapper) > 0;
    }

    @Override
    public List<DynamicFormGroupWithFormsVO> getGroupsWithFormsBySystemId(QueryGroupWithFormsDTO dto) {
        log.info("根据系统ID查询分组及表单列表: systemId={}", dto.getSystemId());
        
        // 1. 根据系统ID查询分组列表
        LambdaQueryWrapper<BDynamicFormGroup> groupQueryWrapper = new LambdaQueryWrapper<>();
        groupQueryWrapper.eq(BDynamicFormGroup::getSystemId, dto.getSystemId());
        groupQueryWrapper.eq(BDynamicFormGroup::getDelFlag, 0);
        groupQueryWrapper.orderByAsc(BDynamicFormGroup::getCreateTime);
        
        List<BDynamicFormGroup> groups = dynamicFormGroupMapper.selectList(groupQueryWrapper);
        
        if (groups.isEmpty()) {
            return new ArrayList<>();
        }
        
        // 2. 对每个分组，查询对应的表单列表
        List<DynamicFormGroupWithFormsVO> result = new ArrayList<>();
        for (BDynamicFormGroup group : groups) {
            DynamicFormGroupWithFormsVO groupVO = new DynamicFormGroupWithFormsVO();
            BeanUtils.copyProperties(group, groupVO);
            
            // 根据分组ID和系统ID查询表单列表
            LambdaQueryWrapper<DynamicFormMetadata> formQueryWrapper = new LambdaQueryWrapper<>();
            formQueryWrapper.eq(DynamicFormMetadata::getGroupId, group.getId());
            formQueryWrapper.eq(DynamicFormMetadata::getSystemId, dto.getSystemId());
            formQueryWrapper.eq(DynamicFormMetadata::getDelFlag, 0);
            formQueryWrapper.orderByAsc(DynamicFormMetadata::getCreateTime);
            
            List<DynamicFormMetadata> forms = dynamicFormMetadataService.list(formQueryWrapper);
            
            // 转换为表单VO列表
            List<DynamicFormMetadataInGroupVO> formVOList = forms.stream()
                    .map(this::convertFormToVO)
                    .collect(Collectors.toList());
            
            groupVO.setFormList(formVOList);
            result.add(groupVO);
        }
        
        log.info("查询完成，共{}个分组", result.size());
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sortReorder(List<DynamicFormGroupSortReorderDTO> dtoList) {
        if(CollectionUtil.isEmpty(dtoList)){
            throw new InvalidParamException("参数不能为空");
        }
        List<Long> groupIdList = dtoList.stream().map(DynamicFormGroupSortReorderDTO::getGroupId).toList();
        if(groupIdList.size() != groupIdList.stream().distinct().count()){
            throw new InvalidParamException("分组ID不能重复");
        }
        // 查询是否有不存在的
        List<BDynamicFormGroup> dynamicFormGroupList = this.lambdaQuery().in(BDynamicFormGroup::getId, groupIdList).eq(BDynamicFormGroup::getDelFlag, 0).list();
        if(dynamicFormGroupList.size() != groupIdList.size()){
            throw new InvalidParamException("部分分组ID不存在");
        }
        List<BDynamicFormGroup> updateList = dtoList.stream().map(dynamicFormGroupSortReorderDTO -> {
            BDynamicFormGroup dynamicFormGroup = new BDynamicFormGroup();
            dynamicFormGroup.setId(dynamicFormGroupSortReorderDTO.getGroupId());
            dynamicFormGroup.setSort(dynamicFormGroupSortReorderDTO.getSort());
            return dynamicFormGroup;
        }).toList();
        boolean batch = this.removeBatchByIds(updateList);
        if(!batch){
            throw new InvalidParamException("排序失败");
        }
    }

    /**
     * 将实体转换为VO
     */
    private DynamicFormGroupVO convertToVO(BDynamicFormGroup group) {
        DynamicFormGroupVO vo = new DynamicFormGroupVO();
        BeanUtils.copyProperties(group, vo);
        return vo;
    }

    /**
     * 将表单元数据实体转换为VO
     */
    private DynamicFormMetadataInGroupVO convertFormToVO(DynamicFormMetadata form) {
        DynamicFormMetadataInGroupVO vo = new DynamicFormMetadataInGroupVO();
        BeanUtils.copyProperties(form, vo);
        return vo;
    }
}
