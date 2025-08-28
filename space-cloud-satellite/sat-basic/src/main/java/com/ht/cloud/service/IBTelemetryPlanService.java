package com.ht.cloud.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.bo.InsTotalBO;
import com.ht.cloud.model.bo.LoginUserAuthSatellite;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.dto.telemetry.QueryTelemetryListDto;
import com.ht.cloud.model.entity.BTelemetryPlan;
import com.ht.cloud.model.entity.SDingTalkLog;
import com.ht.cloud.model.vo.screen.TelemetryInfoVo;
import com.ht.cloud.model.vo.telemetry.LastTelemetryPlanVO;
import com.ht.cloud.model.vo.telemetry.TelemetryVO;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2020-09-28
 */
public interface IBTelemetryPlanService extends IService<BTelemetryPlan> {
    List<BTelemetryPlan> queryTelemetryPlan(Wrapper<BTelemetryPlan> queryWrapper);

    void batchInsert(List<BTelemetryPlan> planList);

    List<SDingTalkLog> getDingLog(BTelemetryPlan telemetryPlan);

    List<InsTotalBO> getInsTotal(BTelemetryPlan telemetryPlan);

    List<TelemetryInfoVo> getScreenPlanList(LoginUserAuthSatellite satelliteListDTO);

    LastTelemetryPlanVO getLastTelemetryPlan(QuerySatelliteDTO satelliteDTO);

    List<TelemetryVO> telemetryList(QueryTelemetryListDto query);
}
