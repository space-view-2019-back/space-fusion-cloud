package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.QueryOrbitChangeDTO;
import com.ht.cloud.model.entity.BAlnesMeanOrbit;
import com.ht.cloud.model.entity.BAlnesOrbitChange;

/**
 * <p>
 * 首圈轨道变化量（日）统计表 服务类
 * </p>
 *
 * @author Wh
 * @since 2026-10-19
 */
public interface IBAlnesOrbitChangeService extends IService<BAlnesOrbitChange> {

    /**
     * 计算并保存今日首圈的轨道变化量（当前首圈高度 - 该圈次上一圈高度）
     *
     * @param meanOrbit       当日首圈 TOD 平根
     * @param orbitCtlId      轨控规划记录ID，可为空
     * @param telemetryPlanId 遥测圈次ID，可为空
     * @return 计算后的记录
     */
    BAlnesOrbitChange recordFirstCircleChange(BAlnesMeanOrbit meanOrbit, Long orbitCtlId, Long telemetryPlanId);

    /**
     * 分页查询轨道变化量（日）
     *
     * @param queryOrbitChangeDTO 查询条件
     * @return 分页结果
     */
    Page<BAlnesOrbitChange> listPage(QueryOrbitChangeDTO queryOrbitChangeDTO);
}
