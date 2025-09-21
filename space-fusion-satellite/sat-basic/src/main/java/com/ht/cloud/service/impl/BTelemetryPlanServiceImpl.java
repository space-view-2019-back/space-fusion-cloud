package com.ht.cloud.service.impl;

import cn.hutool.core.date.LocalDateTimeUtil;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BTelemetryPlanMapper;
import com.ht.cloud.model.bo.InsTotalBO;
import com.ht.cloud.model.bo.LoginUserAuthSatellite;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.dto.telemetry.QueryTelemetryListDto;
import com.ht.cloud.model.entity.BTelemetryPlan;
import com.ht.cloud.model.entity.SDingTalkLog;
import com.ht.cloud.model.vo.screen.TelemetryInfoVo;
import com.ht.cloud.model.vo.telemetry.LastTelemetryPlanVO;
import com.ht.cloud.model.vo.telemetry.TelemetryVO;
import com.ht.cloud.service.IBTelemetryPlanService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2020-09-28
 */
@Service
public class BTelemetryPlanServiceImpl extends ServiceImpl<BTelemetryPlanMapper, BTelemetryPlan> implements IBTelemetryPlanService {

    @Autowired
    BTelemetryPlanMapper telemetryPlanMapper;

    @Override
    public List<BTelemetryPlan> queryTelemetryPlan(Wrapper<BTelemetryPlan> queryWrapper) {
        return telemetryPlanMapper.queryTelemetryPlan(queryWrapper);
    }

    @Override
    public void batchInsert(List<BTelemetryPlan> planList) {
        telemetryPlanMapper.batchInsert(planList);
    }

    @Override
    public List<SDingTalkLog> getDingLog(BTelemetryPlan telemetryPlan) {
        return telemetryPlanMapper.getDingLog(telemetryPlan);
    }

    @Override
    public List<InsTotalBO> getInsTotal(BTelemetryPlan telemetryPlan) {
        return telemetryPlanMapper.getInsTotal(telemetryPlan.getId());
    }

    @Override
    public List<TelemetryInfoVo> getScreenPlanList(LoginUserAuthSatellite satelliteListDTO) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startTime = now.minusDays(1), endTime = LocalDateTimeUtil.endOfDay(now.plusDays(1));
        return telemetryPlanMapper.getScreenPlanList(satelliteListDTO, startTime, endTime);
    }

    @Override
    public LastTelemetryPlanVO getLastTelemetryPlan(QuerySatelliteDTO satelliteDTO) {
        LocalDateTime endTime = LocalDateTime.now(), startTime = endTime.minusYears(2);
        return telemetryPlanMapper.getLastTelemetryPlan(satelliteDTO, startTime, endTime);
    }

    @Override
    public List<TelemetryVO> telemetryList(QueryTelemetryListDto query) {
        return telemetryPlanMapper.telemetryList(query);
    }
}
