package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.model.dto.kpi.KpiExamPlanProcessDTO;
import com.ht.cloud.model.entity.BKpiExamineProcess;
import com.ht.cloud.dao.mapper.BKpiExamineProcessMapper;
import com.ht.cloud.service.IBKpiExamineProcessService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.core.exception.InvalidParamException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 考核计划流程 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-10
 */
@Service
public class BKpiExamineProcessServiceImpl extends ServiceImpl<BKpiExamineProcessMapper, BKpiExamineProcess> implements IBKpiExamineProcessService {

    @Override
    public void saveData(KpiExamPlanProcessDTO kpiExamPlanProcessDTO, List<Long> removeIds) {
        boolean saveOrUpdateBatch = saveOrUpdateBatch(kpiExamPlanProcessDTO.transEntity());
        if (!saveOrUpdateBatch) {
            throw new InvalidParamException("保存失败1");
        }
        if (CollectionUtil.isNotEmpty(removeIds)) {
            boolean removeByIds = removeByIds(removeIds);
            if (!removeByIds) {
                throw new InvalidParamException("保存失败2");
            }
        }
    }
}
