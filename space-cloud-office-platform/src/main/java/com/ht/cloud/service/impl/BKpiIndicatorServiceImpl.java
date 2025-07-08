package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BKpiIndicatorMapper;
import com.ht.cloud.model.dto.kpi.KpiIndicatorDTO;
import com.ht.cloud.model.dto.kpi.KpiIndicatorStatusDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiIndicatorDTO;
import com.ht.cloud.model.entity.BKpiIndicator;
import com.ht.cloud.service.IBKpiIndicatorService;
import com.sf.core.model.enums.EnableStatusEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * <p>
 * 指标信息表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-10
 */
@Slf4j
@Service
public class BKpiIndicatorServiceImpl extends ServiceImpl<BKpiIndicatorMapper, BKpiIndicator> implements IBKpiIndicatorService {

    @Autowired
    private BKpiIndicatorMapper bkpiIndicatorMapper;

    /**
     * 添加KPI考核指标
     *
     * @param kpiIndicatorDTO KPI指标数据传输对象
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveKpiIndicator(KpiIndicatorDTO kpiIndicatorDTO) {
        // 处理数据
        kpiIndicatorDTO.processData();
        // DTO转实体
        BKpiIndicator kpiIndicator = new BKpiIndicator();
        BeanUtils.copyProperties(kpiIndicatorDTO, kpiIndicator);
        Long id = kpiIndicatorDTO.getId();
        boolean isCreate = Objects.isNull(id);
        if (isCreate) {
            kpiIndicator.setStatus(EnableStatusEnum.ENABLE);
        }
        // 保存实体
        boolean saved = this.saveOrUpdate(kpiIndicator);
        if (saved) {
            log.info("KPI指标添加成功，ID: {}", kpiIndicator.getId());
        } else {
            log.error("KPI指标添加失败");
        }
    }

    @Override
    public boolean changeIndicatorStatus(KpiIndicatorStatusDTO statusDTO) {
        boolean update = lambdaUpdate().eq(BKpiIndicator::getId, statusDTO.getId())
                .eq(BKpiIndicator::getId, statusDTO.getId())
                .set(BKpiIndicator::getStatus, statusDTO.getStatus())
                .update();
        return update;
    }

    @Override
    public Page<BKpiIndicator> listPage(QueryKpiIndicatorDTO queryDto) {
        return bkpiIndicatorMapper.listPage( queryDto);
    }

    @Override
    public Map<String, Long> dataMap() {
        return lambdaQuery().list().stream().collect(Collectors.toMap(BKpiIndicator::getHrId,BKpiIndicator::getId,(e1, e2)->e1));
    }
}
