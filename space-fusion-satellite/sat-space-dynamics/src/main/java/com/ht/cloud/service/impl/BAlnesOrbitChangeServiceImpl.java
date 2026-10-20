package com.ht.cloud.service.impl;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BAlnesOrbitChangeMapper;
import com.ht.cloud.model.dto.QueryOrbitChangeDTO;
import com.ht.cloud.model.entity.BAlnesMeanOrbit;
import com.ht.cloud.model.entity.BAlnesOrbitChange;
import com.ht.cloud.service.IBAlnesMeanOrbitService;
import com.ht.cloud.service.IBAlnesOrbitChangeService;
import com.ht.cloud.utils.orbit.OrbitUtil;
import com.sf.core.constant.SfCoreSystemGlobalConstant;
import com.sf.core.exception.InvalidParamException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * <p>
 * 首圈轨道变化量（日）统计表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2026-10-19
 */
@Slf4j
@Service
public class BAlnesOrbitChangeServiceImpl extends ServiceImpl<BAlnesOrbitChangeMapper, BAlnesOrbitChange> implements IBAlnesOrbitChangeService {

    /**
     * 高度类数据保留小数位
     */
    private static final int HEIGHT_SCALE = 5;

    @Autowired
    private BAlnesOrbitChangeMapper alnesOrbitChangeMapper;

    @Autowired
    private IBAlnesMeanOrbitService alnesMeanOrbitService;

    @Override
    public BAlnesOrbitChange recordFirstCircleChange(BAlnesMeanOrbit meanOrbit, Long orbitCtlId, Long telemetryPlanId) {
        if (ObjectUtil.isNull(meanOrbit) || ObjectUtil.isNull(meanOrbit.getSatelliteId())) {
            throw new InvalidParamException("平根轨道数据为空，无法计算轨道变化量");
        }
        Long satelliteId = meanOrbit.getSatelliteId();
        LocalDateTime generateAt = LocalDateTime.now();
        LocalDateTime todayStart = generateAt.toLocalDate().atStartOfDay();

        double semiMajorAxis = meanOrbit.getSemiMajorAxis();
        double eccentricity = meanOrbit.getEccentricity();
        double[] perigeeApogeeHeight = OrbitUtil.perigeeApogeeHeight(semiMajorAxis, eccentricity);
        double perigeeHeight = perigeeApogeeHeight[0];
        double apogeeHeight = perigeeApogeeHeight[1];
        double currentOrbitHeight = semiMajorAxis - OrbitUtil.RE;

        // 上一圈平根：本表一天只落一条首圈记录，取本表历史会得到“上一日首圈”，必须回查逐圈平根
        BAlnesMeanOrbit lastMeanOrbit = ObjectUtil.isNull(meanOrbit.getSatelliteAt())
                ? null
                : alnesMeanOrbitService.getLastMeanOrbitBefore(meanOrbit.getSatelliteId(), meanOrbit.getSatelliteAt());
        Double lastOrbitHeight = ObjectUtil.isNull(lastMeanOrbit)
                ? null
                : lastMeanOrbit.getSemiMajorAxis() - OrbitUtil.RE;
        Double orbitHeightChange = ObjectUtil.isNull(lastOrbitHeight)
                ? null
                : currentOrbitHeight - lastOrbitHeight;

        BAlnesOrbitChange orbitChange = new BAlnesOrbitChange()
                .setSatelliteId(satelliteId)
                .setTelemetryPlanId(telemetryPlanId)
                .setOrbitCtlId(orbitCtlId)
                .setGenerateAt(generateAt)
                .setSatelliteAt(meanOrbit.getSatelliteAt())
                .setLastMeanOrbitId(ObjectUtil.isNull(lastMeanOrbit) ? null : lastMeanOrbit.getId())
                .setLastOrbitHeight(round(lastOrbitHeight))
                .setCurrentOrbitHeight(round(currentOrbitHeight))
                .setOrbitHeightChange(round(orbitHeightChange))
                .setPerigeeHeight(round(perigeeHeight))
                .setApogeeHeight(round(apogeeHeight))
                .setApogeePerigeeDiff(round(apogeeHeight - perigeeHeight))
                .setCreateAt(generateAt);

        // 幂等：同一卫星同一自然日只保留一条（今日重复触发时覆盖更新）
        BAlnesOrbitChange exist = lambdaQuery()
                .eq(BAlnesOrbitChange::getSatelliteId, satelliteId)
                .ge(BAlnesOrbitChange::getGenerateAt, todayStart)
                .lt(BAlnesOrbitChange::getGenerateAt, todayStart.plusDays(1))
                .last(SfCoreSystemGlobalConstant.LAST_ONE)
                .one();
        if (ObjectUtil.isNotNull(exist)) {
            orbitChange.setId(exist.getId());
            orbitChange.setCreateAt(exist.getCreateAt());
            updateById(orbitChange);
            log.info("轨道变化量更新成功 {} 生成日期【{}】变化量【{}】km", satelliteId,
                    LocalDateTimeUtil.formatNormal(generateAt), orbitChange.getOrbitHeightChange());
        } else {
            save(orbitChange);
            log.info("轨道变化量保存成功 {} 生成日期【{}】变化量【{}】km", satelliteId,
                    LocalDateTimeUtil.formatNormal(generateAt), orbitChange.getOrbitHeightChange());
        }
        return orbitChange;
    }

    @Override
    public Page<BAlnesOrbitChange> listPage(QueryOrbitChangeDTO queryOrbitChangeDTO) {
        return alnesOrbitChangeMapper.listPage(queryOrbitChangeDTO);
    }

    /**
     * 高度保留5位小数，空值透传
     */
    private Double round(Double value) {
        if (ObjectUtil.isNull(value)) {
            return null;
        }
        return BigDecimal.valueOf(value).setScale(HEIGHT_SCALE, RoundingMode.HALF_UP).doubleValue();
    }
}
