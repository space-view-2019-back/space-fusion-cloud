package com.wfms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wfms.dao.mapper.BEstimateWorkDurationWeightMapper;
import com.wfms.dto.estimateWorkDurationWeight.BatchDeleteEstimateWorkDurationWeightDTO;
import com.wfms.dto.estimateWorkDurationWeight.QueryEstimateWorkDurationWeightDTO;
import com.wfms.dto.estimateWorkDurationWeight.SaveEstimateWorkDurationWeightDTO;
import com.wfms.entity.BEstimateWorkDurationWeight;
import com.wfms.entity.BTechGroup;
import com.wfms.entity.BWorkType;
import com.wfms.service.IBEstimateWorkDurationWeightService;
import com.wfms.service.IBTechGroupService;
import com.wfms.service.IBWorkTypeService;
import com.wfms.vo.estimateWorkDurationWeight.EstimateWorkDurationWeightVo;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * <p>
 * 预计工时加权配置表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2026-03-13
 */
@Service
public class BEstimateWorkDurationWeightServiceImpl extends ServiceImpl<BEstimateWorkDurationWeightMapper, BEstimateWorkDurationWeight> implements IBEstimateWorkDurationWeightService {

    /**
     * modelList 中第二层（叶子层）对应的 BWorkType.level 值
     * 结构：型号项目(level=1) → 大类(level=2) → 型号(level=3)
     */
    private static final int MODEL_STYLE_LEVEL = 3;

    @Autowired
    @Lazy
    private IBWorkTypeService workTypeService;

    @Autowired
    @Lazy
    private IBTechGroupService techGroupService;

    @Override
    public Page<EstimateWorkDurationWeightVo> getListPage(QueryEstimateWorkDurationWeightDTO query) {
        LambdaQueryWrapper<BEstimateWorkDurationWeight> wrapper = new LambdaQueryWrapper<BEstimateWorkDurationWeight>()
                .eq(BEstimateWorkDurationWeight::getDeleteFlag, false)
                .eq(query.getStyleId() != null, BEstimateWorkDurationWeight::getStyleId, query.getStyleId())
                .eq(query.getWorkType() != null, BEstimateWorkDurationWeight::getWorkType, query.getWorkType())
                .eq(query.getTechGroupId() != null, BEstimateWorkDurationWeight::getTechGroupId, query.getTechGroupId())
                .orderByDesc(BEstimateWorkDurationWeight::getCreateTime);

        Page<BEstimateWorkDurationWeight> entityPage = this.page(new Page<>(query.getCurrent(), query.getSize()), wrapper);

        Page<EstimateWorkDurationWeightVo> voPage = new Page<>(entityPage.getCurrent(), entityPage.getSize(), entityPage.getTotal());
        List<EstimateWorkDurationWeightVo> voList = entityPage.getRecords().stream().map(entity -> {
            EstimateWorkDurationWeightVo vo = new EstimateWorkDurationWeightVo();
            BeanUtils.copyProperties(entity, vo);
            return vo;
        }).collect(Collectors.toList());
        voPage.setRecords(voList);
        return voPage;
    }

    @Override
    public EstimateWorkDurationWeightVo saveOrUpdateWeight(SaveEstimateWorkDurationWeightDTO dto) {
        // 校验型号（styleId）：必须存在、未删除、且为 modelList 第二层（level=3）
        validateStyleId(dto.getStyleId());

        // 校验专业组（techGroupId）：必须存在且未删除
        validateTechGroupId(dto.getTechGroupId());

        BEstimateWorkDurationWeight entity;
        if (dto.getId() != null) {
            entity = this.getById(dto.getId());
            if (entity == null) {
                throw new RuntimeException("记录不存在，ID：" + dto.getId());
            }
        } else {
            entity = new BEstimateWorkDurationWeight();
            entity.setDeleteFlag(false);
        }
        entity.setStyleId(dto.getStyleId());
        entity.setWorkType(dto.getWorkType());
        entity.setTechGroupId(dto.getTechGroupId());
        entity.setWeight(dto.getWeight());
        this.saveOrUpdate(entity);

        EstimateWorkDurationWeightVo vo = new EstimateWorkDurationWeightVo();
        BeanUtils.copyProperties(entity, vo);
        return vo;
    }

    @Override
    public void removeWeight(Long id) {
        BEstimateWorkDurationWeight entity = this.getById(id);
        if (entity == null) {
            throw new RuntimeException("记录不存在，ID：" + id);
        }
        entity.setDeleteFlag(true);
        this.updateById(entity);
    }

    @Override
    public void batchRemoveWeight(BatchDeleteEstimateWorkDurationWeightDTO dto) {
        List<BEstimateWorkDurationWeight> list = this.listByIds(dto.getIds());
        list.forEach(entity -> entity.setDeleteFlag(true));
        this.updateBatchById(list);
    }

    /**
     * 校验型号ID：
     * 1. 数据库中存在且未被物理删除
     * 2. 层级必须为 MODEL_STYLE_LEVEL（即 modelList 接口返回树的第二层，对应 BWorkType.level=3）
     */
    private void validateStyleId(Long styleId) {
        BWorkType workType = workTypeService.getById(styleId);
        if (workType == null || workType.isDelete()) {
            throw new RuntimeException("型号不存在，styleId：" + styleId);
        }
        if (workType.getLevel() == null || workType.getLevel() != MODEL_STYLE_LEVEL) {
            throw new RuntimeException("styleId 必须为型号列表第二层数据（level=" + MODEL_STYLE_LEVEL + "），当前 level=" + workType.getLevel());
        }
    }

    /**
     * 校验专业组ID：必须存在且未被逻辑删除
     */
    private void validateTechGroupId(Long techGroupId) {
        BTechGroup techGroup = techGroupService.getValidById(techGroupId);
        if (techGroup == null) {
            throw new RuntimeException("专业组不存在或已被删除，techGroupId：" + techGroupId);
        }
    }
}
