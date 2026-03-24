package com.wfms.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.poi.excel.ExcelReader;
import cn.hutool.poi.excel.ExcelUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.wfms.constant.SystemGlobalConstant;
import com.wfms.dao.mapper.BEstimateWorkDurationWeightMapper;
import com.wfms.dto.estimateWorkDurationWeight.BatchDeleteEstimateWorkDurationWeightDTO;
import com.wfms.dto.estimateWorkDurationWeight.QueryEstimateWorkDurationWeightDTO;
import com.wfms.dto.estimateWorkDurationWeight.SaveEstimateWorkDurationWeightDTO;
import com.wfms.entity.BEstimateWorkDurationWeight;
import com.wfms.entity.BTechGroup;
import com.wfms.entity.BWorkType;
import com.wfms.enums.WorkTypeEnum;
import com.wfms.service.IBEstimateWorkDurationWeightService;
import com.wfms.service.IBTechGroupService;
import com.wfms.service.IBWorkTypeService;
import com.wfms.vo.estimateWorkDurationWeight.EstimateWorkDurationWeightVo;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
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

        // 批量查询专业组名称，避免 N+1
        Set<Long> techGroupIds = entityPage.getRecords().stream()
                .map(BEstimateWorkDurationWeight::getTechGroupId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());
        Map<Long, String> techGroupNameMap = techGroupIds.isEmpty()
                ? java.util.Collections.emptyMap()
                : techGroupService.listByIds(techGroupIds).stream()
                        .collect(Collectors.toMap(BTechGroup::getId, BTechGroup::getTechGroup));

        // 批量查询型号名称，避免 N+1
        Set<Long> styleIds = entityPage.getRecords().stream()
                .map(BEstimateWorkDurationWeight::getStyleId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());
        Map<Long, String> workTypeNameMap = styleIds.isEmpty()
                ? java.util.Collections.emptyMap()
                : workTypeService.listByIds(styleIds).stream()
                        .collect(Collectors.toMap(BWorkType::getId, BWorkType::getName));

        Page<EstimateWorkDurationWeightVo> voPage = new Page<>(entityPage.getCurrent(), entityPage.getSize(), entityPage.getTotal());
        List<EstimateWorkDurationWeightVo> voList = entityPage.getRecords().stream().map(entity -> {
            EstimateWorkDurationWeightVo vo = new EstimateWorkDurationWeightVo();
            BeanUtils.copyProperties(entity, vo);
            vo.setTechGroupName(techGroupNameMap.get(entity.getTechGroupId()));
            vo.setWorkTypeName(workTypeNameMap.get(entity.getStyleId()));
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

        // 校验唯一性：style_id + work_type + tech_group_id 在未删除数据中唯一
        LambdaQueryWrapper<BEstimateWorkDurationWeight> uniqueWrapper = new LambdaQueryWrapper<BEstimateWorkDurationWeight>()
                .eq(BEstimateWorkDurationWeight::getStyleId, dto.getStyleId())
                .eq(BEstimateWorkDurationWeight::getWorkType, dto.getWorkType())
                .eq(BEstimateWorkDurationWeight::getTechGroupId, dto.getTechGroupId())
                .eq(BEstimateWorkDurationWeight::getDeleteFlag, false);
        if (dto.getId() != null) {
            uniqueWrapper.ne(BEstimateWorkDurationWeight::getId, dto.getId());
        }
        if (this.count(uniqueWrapper) > 0) {
            throw new RuntimeException("该型号 + 工种 + 专业组组合已存在配置，不允许重复");
        }

        BEstimateWorkDurationWeight entity;
        if (dto.getId() != null) {
            entity = this.getById(dto.getId());
            if (entity == null) {
                throw new RuntimeException("记录不存在，ID：" + dto.getId());
            }
            entity.setUpdateTime(LocalDateTime.now());
            entity.setUpdateUserId(dto.getLoginId());
        } else {
            entity = new BEstimateWorkDurationWeight();
            entity.setDeleteFlag(false);
            entity.setCreateTime(LocalDateTime.now());
            entity.setCreateUserId(dto.getLoginId());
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

    @Override
    public String importEstimateWorkDurationWeight(MultipartFile file) {
        // 1. 读取 Excel 原始数据
        List<List<Object>> rawData;
        try (InputStream is = file.getInputStream();
             ExcelReader reader = ExcelUtil.getReader(is)) {
            rawData = reader.read();
        } catch (IOException e) {
            throw new InvalidParamException("文件读取失败: " + e.getMessage());
        }

        // Excel 格式：第0行为大标题行（「型号」合并单元格），第1行为列头行，第2行起为数据行
        if (rawData == null || rawData.size() < 3) {
            throw new InvalidParamException("Excel数据为空或缺少数据行（需要大标题行、列头行和至少一行数据）");
        }

        // 第1行（index=1）为实际列头：专业工作 | 类型 | {第一层}***{第二层} | ...
        List<Object> headerRow = rawData.get(1);
        if (headerRow.size() < 3) {
            throw new InvalidParamException("Excel格式错误：至少需要「专业工作」、「类型」和一列型号数据");
        }

        // 2. 加载型号树，构建查找映射
        // 结构：型号项目(level=1) → 第一层(level=2) → 第二层/型号(level=3，即styleId)
        List<BWorkType> modelTree = workTypeService.getModelProject(SystemGlobalConstant.MODEL_PROJECT);
        // 第一层名称 → 第一层ID
        Map<String, Long> l2NameToIdMap = new HashMap<>();
        // 第一层ID → (第二层名称 → styleId)
        Map<Long, Map<String, Long>> l2IdToL3Map = new HashMap<>();
        if (CollectionUtil.isNotEmpty(modelTree)) {
            for (BWorkType wt : modelTree) {
                if (wt.isDelete()) {
                    continue;
                }
                if (Integer.valueOf(2).equals(wt.getLevel())) {
                    l2NameToIdMap.put(wt.getName(), wt.getId());
                    l2IdToL3Map.putIfAbsent(wt.getId(), new HashMap<>());
                } else if (Integer.valueOf(MODEL_STYLE_LEVEL).equals(wt.getLevel())) {
                    l2IdToL3Map.computeIfAbsent(wt.getParentId(), k -> new HashMap<>())
                            .put(wt.getName(), wt.getId());
                }
            }
        }

        // 3. 解析并校验列头中的型号（第3列起，格式：「第一层名称***第二层名称」）
        List<String> invalidModels = new ArrayList<>();
        // 列索引 → styleId，保持顺序
        Map<Integer, Long> colIndexToStyleId = new LinkedHashMap<>();
        for (int i = 2; i < headerRow.size(); i++) {
            String colHeader = StrUtil.toStringOrNull(headerRow.get(i));
            if (StrUtil.isBlank(colHeader)) {
                continue;
            }
            colHeader = colHeader.trim();
            int sepIdx = colHeader.indexOf("***");
            if (sepIdx < 0) {
                invalidModels.add(colHeader + "（格式错误，应为「第一层名称***第二层名称」）");
                continue;
            }
            String l2Name = colHeader.substring(0, sepIdx).trim();
            String l3Name = colHeader.substring(sepIdx + 3).trim();
            Long l2Id = l2NameToIdMap.get(l2Name);
            if (l2Id == null) {
                invalidModels.add(l2Name + "***" + l3Name);
                continue;
            }
            Map<String, Long> l3Map = l2IdToL3Map.get(l2Id);
            Long styleId = l3Map != null ? l3Map.get(l3Name) : null;
            if (styleId == null) {
                invalidModels.add(l2Name + "***" + l3Name);
            } else {
                colIndexToStyleId.put(i, styleId);
            }
        }
        if (!invalidModels.isEmpty()) {
            throw new InvalidParamException("以下型号不存在，请新增型号后重新导入或修改Excel：" + String.join("、", invalidModels));
        }

        // 4. 校验所有数据行中「类型」列的值是否合法（数据行从 index=2 开始）
        Map<String, WorkTypeEnum> workTypeDescMap = new HashMap<>();
        for (WorkTypeEnum wte : WorkTypeEnum.values()) {
            workTypeDescMap.put(wte.getDesc(), wte);
        }
        List<String> invalidWorkTypes = new ArrayList<>();
        for (int rowIdx = 2; rowIdx < rawData.size(); rowIdx++) {
            List<Object> row = rawData.get(rowIdx);
            if (CollectionUtil.isEmpty(row)) {
                continue;
            }
            String workTypeStr = row.size() > 1 ? StrUtil.toStringOrNull(row.get(1)) : null;
            if (StrUtil.isBlank(workTypeStr)) {
                continue;
            }
            workTypeStr = workTypeStr.trim();
            if (!workTypeDescMap.containsKey(workTypeStr)) {
                invalidWorkTypes.add("第" + (rowIdx + 1) + "行类型「" + workTypeStr + "」");
            }
        }
        if (!invalidWorkTypes.isEmpty()) {
            throw new InvalidParamException("以下行的类型值无效，请修改Excel（有效值：研制、AIT及飞控在轨）：" + String.join("、", invalidWorkTypes));
        }

        // 5. 处理数据行
        Long curUserId = SpaceFusionStpUtil.getLoginId();
        LocalDateTime now = LocalDateTime.now();
        int createCount = 0, updateCount = 0, skipCount = 0;

        // 预加载所有专业组（名称→ID），不存在的在循环中按需新建
        Map<String, Long> techGroupNameToIdCache = techGroupService.lambdaQuery()
                .select(BTechGroup::getId, BTechGroup::getTechGroup)
                .eq(BTechGroup::getDeleteFlag, Boolean.FALSE)
                .list().stream()
                .collect(Collectors.toMap(BTechGroup::getTechGroup, BTechGroup::getId, (a, b) -> a));

        // 数据行从 index=2 开始（index=0 为「型号」大标题行，index=1 为列头行）
        for (int rowIdx = 2; rowIdx < rawData.size(); rowIdx++) {
            List<Object> row = rawData.get(rowIdx);
            if (CollectionUtil.isEmpty(row)) {
                continue;
            }
            String techGroupName = row.size() > 0 ? StrUtil.toStringOrNull(row.get(0)) : null;
            String workTypeStr = row.size() > 1 ? StrUtil.toStringOrNull(row.get(1)) : null;
            if (StrUtil.isBlank(techGroupName) || StrUtil.isBlank(workTypeStr)) {
                continue;
            }
            techGroupName = techGroupName.trim();
            workTypeStr = workTypeStr.trim();
            WorkTypeEnum workType = workTypeDescMap.get(workTypeStr);

            // 专业组不存在则自动新建，并更新本地缓存供后续行复用
            final String finalTechGroupName = techGroupName;
            Long techGroupId = techGroupNameToIdCache.computeIfAbsent(techGroupName, name -> {
                BTechGroup created = techGroupService.getOrCreateByName(finalTechGroupName);
                return created.getId();
            });

            // 遍历每个型号列，处理权重
            for (Map.Entry<Integer, Long> entry : colIndexToStyleId.entrySet()) {
                int colIdx = entry.getKey();
                Long styleId = entry.getValue();
                Object weightObj = row.size() > colIdx ? row.get(colIdx) : null;
                if (weightObj == null || StrUtil.isBlank(weightObj.toString())) {
                    continue;
                }
                BigDecimal weight;
                try {
                    weight = new BigDecimal(weightObj.toString().trim());
                } catch (NumberFormatException e) {
                    continue;
                }

                // 查询是否已存在（专业工作+类型+型号 组合）
                BEstimateWorkDurationWeight existing = lambdaQuery()
                        .eq(BEstimateWorkDurationWeight::getTechGroupId, techGroupId)
                        .eq(BEstimateWorkDurationWeight::getWorkType, workType)
                        .eq(BEstimateWorkDurationWeight::getStyleId, styleId)
                        .eq(BEstimateWorkDurationWeight::getDeleteFlag, false)
                        .one();

                if (existing != null) {
                    if (existing.getWeight() != null && existing.getWeight().compareTo(weight) == 0) {
                        skipCount++;
                    } else {
                        existing.setWeight(weight)
                                .setUpdateUserId(curUserId)
                                .setUpdateTime(now);
                        updateById(existing);
                        updateCount++;
                    }
                } else {
                    BEstimateWorkDurationWeight newRecord = new BEstimateWorkDurationWeight();
                    newRecord.setTechGroupId(techGroupId)
                            .setWorkType(workType)
                            .setStyleId(styleId)
                            .setWeight(weight)
                            .setCreateUserId(curUserId)
                            .setCreateTime(now)
                            .setUpdateUserId(curUserId)
                            .setUpdateTime(now)
                            .setDeleteFlag(false);
                    save(newRecord);
                    createCount++;
                }
            }
        }

        return "导入成功，共新增 " + createCount + " 条，更新 " + updateCount + " 条，忽略 " + skipCount + " 条";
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
