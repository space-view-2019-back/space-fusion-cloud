package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.dao.mapper.TDBFrameDataMapper;
import com.ht.cloud.dao.mapper.TDTempBFrameDataMapper;
import com.ht.cloud.factory.TelemetryFrameFactory;
import com.ht.cloud.model.bo.TelemetryFrameDataMessage;
import com.ht.cloud.model.dto.telemetry.QueryFrameTdPageDTO;
import com.ht.cloud.model.entity.BFrameData;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.enums.TimeTypeEnum;
import com.ht.cloud.model.vo.FrameUnpackResult;
import com.ht.cloud.model.vo.frame.ShowFramePackageVo;
import com.ht.cloud.model.vo.frame.ShowFrameVo;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.ITDBFrameDataService;
import com.ht.cloud.service.ITDTempBFrameDataService;
import com.ht.cloud.utils.CommonUtil;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.SqlExecutor;
import com.sf.core.utils.ThreadUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.UncategorizedSQLException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-04-28
 */
@Slf4j
@Service
@DS("tempTdMaster")
public class TDTempBFrameDataServiceImpl implements ITDTempBFrameDataService {

    @Autowired
    private TDTempBFrameDataMapper tdTempBFrameDataMapper;

    @Override
    public BFrameData query(Long satelliteI) {
        return tdTempBFrameDataMapper.query(satelliteI);
    }

    @Override
    public List<BFrameData> queryByTime(Long satelliteId, Long startTime, Long endTime) {
        return tdTempBFrameDataMapper.queryByTime(satelliteId,startTime,endTime);
    }
}
