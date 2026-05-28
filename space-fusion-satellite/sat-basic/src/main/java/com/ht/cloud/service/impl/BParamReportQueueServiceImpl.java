package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.dao.mapper.BParamReportQueueMapper;
import com.ht.cloud.model.dto.report.GenerateParamReportDTO;
import com.ht.cloud.model.dto.report.ParamReportQueueDTO;
import com.ht.cloud.model.dto.report.QueryParamReportQueueDTO;
import com.ht.cloud.model.entity.BParamReport;
import com.ht.cloud.model.entity.BParamReportQueue;
import com.ht.cloud.model.enums.ReportQueueStatusEnum;
import com.ht.cloud.model.vo.report.ParamReportQueueVO;
import com.ht.cloud.service.IBParamReportQueueService;
import com.ht.cloud.service.IBParamReportService;
import com.ht.cloud.service.feign.SatTelemetryStatisticsFeignService;
import com.sf.api.feign.SpaceFusionBasicFeignService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.MD5Utils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * <p>
 * 报表规划队列表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2026-05-20
 */
@Slf4j
@Service
public class BParamReportQueueServiceImpl extends ServiceImpl<BParamReportQueueMapper, BParamReportQueue> implements IBParamReportQueueService {

    @Autowired
    private BParamReportQueueMapper paramReportQueueMapper;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private IRedisService redisService;

    @Autowired
    private IBParamReportService paramReportService;

    @Autowired
    private SatTelemetryStatisticsFeignService satTelemetryStatisticsFeignService;

    @Override
    public Page<ParamReportQueueVO> listPage(QueryParamReportQueueDTO dto) {
        Page<ParamReportQueueVO> page = paramReportQueueMapper.listPage(dto);
        if (CollectionUtil.isNotEmpty(page.getRecords())) {
            Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
            page.getRecords().forEach(vo -> {
                vo.setCreatedUser(userBasicInfoVoMap.get(vo.getCreatedBy()).getNickname());
                if (StrUtil.isNotBlank(vo.getSharedUsers())) {
                    vo.setSharedUserList(JacksonUtil.jsonToList(vo.getSharedUsers(), Long.class).stream().map(item -> userBasicInfoVoMap.get(item).getNickname()).toList());
                }
            });
        }
        return page;
    }

    @Override
    public Long countHandleReport(Long userId) {
        return lambdaQuery()
                .eq(BParamReportQueue::getCreatedBy, userId)
                .in(BParamReportQueue::getStatus, ReportQueueStatusEnum.QUEUING, ReportQueueStatusEnum.GENERATING)
                .count();
    }

    @Override
    public String addReportQueue(ParamReportQueueDTO dto, Long userId) {
        // 计算queueMd5，避免重复提交
        String queueMd5 = MD5Utils.toMD5(dto.getSatelliteId() + JacksonUtil.toJsonString(dto.getParamReportDtls()) + JacksonUtil.toJsonString(dto.getTimeRanges()) + userId);

        // 检查是否存在相同条件且正在处理的队列
        long existCount = lambdaQuery()
                .eq(BParamReportQueue::getQueueMd5, queueMd5)
                .in(BParamReportQueue::getStatus, ReportQueueStatusEnum.QUEUING, ReportQueueStatusEnum.GENERATING)
                .count();
        if (existCount > 0) {
            throw new InvalidParamException("已存在相同条件的报表队列，请勿重复提交");
        }

        // 生成queueNo，格式 HRP-yyyyMMdd-NNN
        String dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String redisKey = String.format(SatRedisGlobalConstant.STRING_SMC_BASIC_REPORT_QUEUE_SEQ, dateStr);
        Long seq = redisService.incr(redisKey, 1);
        String queueNo = String.format("RPT-%s-%03d", dateStr, seq);

        // 构建实体并入库
        BParamReportQueue queue = new BParamReportQueue();
        queue.setSatelliteId(dto.getSatelliteId());
        queue.setQueueNo(queueNo);
        queue.setReportName(dto.getReportName());
        queue.setQueryCondition(JacksonUtil.toJsonString(dto));
        queue.setStatus(ReportQueueStatusEnum.GENERATING);
        queue.setProgressPercent(BigDecimal.ZERO);
        queue.setCreatedBy(userId);
        queue.setQueueMd5(queueMd5);
        save(queue);

        // 异步执行报表生成
        executeReportQueue(queue.getId(), dto, userId);

        return queueNo;
    }

    private void executeReportQueue(Long queueId, ParamReportQueueDTO dto, Long userId) {
        Set<Long> satelliteIds = new HashSet<>();
        satelliteIds.add(dto.getSatelliteId());
        if(!dto.singleSate() && CollectionUtil.isNotEmpty(dto.getBatchSatelliteIds())){
            satelliteIds.addAll(dto.getBatchSatelliteIds());
        }
        GenerateParamReportDTO generateParamReportDTO = new GenerateParamReportDTO(new ArrayList<>());
        List<BParamReport> reportList = satelliteIds.stream().map(satelliteId -> {
            // 生成BParamReport
            BParamReport report = new BParamReport();
            report.setId(IdUtil.getSnowflakeNextId());
            report.setReportQueueId(queueId);
            report.setReportName(dto.getReportName());
            report.setReportDesc(dto.getReportDesc());
            report.setSatelliteId(satelliteId);
            report.setCreatedBy(userId);
            report.setCreatedAt(LocalDateTime.now());
            report.setProgressPercent(BigDecimal.ZERO);
            report.setStatus(ReportQueueStatusEnum.QUEUING);
            generateParamReportDTO.getReportIds().add(report.getId());
            return report;
        }).toList();
        paramReportService.saveBatch(reportList);
        satTelemetryStatisticsFeignService.generateParamData(generateParamReportDTO);
    }

}
