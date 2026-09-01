package com.ht.cloud.service.impl;

import cn.hutool.core.convert.Convert;
import cn.hutool.poi.excel.ExcelReader;
import cn.hutool.poi.excel.ExcelUtil;
import com.ht.cloud.constant.SatCustomDictGlobalConstant;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.bo.DingTalkMessage;
import com.ht.cloud.model.entity.BDataTransmissionTask;
import com.ht.cloud.model.entity.BStation;
import com.ht.cloud.model.entity.DCustomDict;
import com.ht.cloud.model.enums.DingTalkLogEnum;
import com.ht.cloud.model.vo.DataTransTaskVerifyVO;
import com.ht.cloud.service.IBDataTransmissionTaskService;
import com.ht.cloud.service.IBStationService;
import com.ht.cloud.service.IDCustomDictService;
import com.ht.cloud.service.IDataTransTaskVerifyService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import com.sf.mq.service.IRocketMQService;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 数传圈次核对服务实现
 */
@Slf4j
@Service
public class DataTransTaskVerifyServiceImpl implements IDataTransTaskVerifyService {

    /**
     * Excel 时间与数据库时间的匹配容差（秒）
     */
    private static final long MATCH_TOLERANCE_SECONDS = 75;

    /**
     * 数据库查询时间范围外扩（分钟）
     */
    private static final long QUERY_BUFFER_MINUTES = 2;

    /**
     * 卫星代号映射字典名称
     */
    private static final String CODE_MAP_DICT_NAME = "数传圈次核对-卫星代号映射";

    /**
     * 卫星名称映射字典名称
     */
    private static final String NAME_MAP_DICT_NAME = "数传圈次核对-卫星名称映射";

    @Autowired
    private IBDataTransmissionTaskService dataTransmissionTaskService;
    @Autowired
    private IBStationService stationService;
    @Autowired
    private IDCustomDictService customDictService;
    @Autowired
    private IRocketMQService rocketMQService;

    @Data
    @AllArgsConstructor
    private static class ExcelRecord {

        /**
         * 卫星标识（卫星代号或卫星名称）
         */
        private String identifier;

        /**
         * 开始时间
         */
        private LocalDateTime startTime;

        /**
         * 结束时间
         */
        private LocalDateTime endTime;

        /**
         * 设备名称
         */
        private String stationName;
    }

    @Override
    public DataTransTaskVerifyVO verify(InputStream in, LocalDateTime startTime, LocalDateTime endTime, boolean sendDingTalk) {
        // 1. 读取卫星映射配置（Excel标识 -> 数据库代号）
        Map<String, String> codeMap = getDictMapping(SatCustomDictGlobalConstant.DATA_TRANS_SAT_CODE_MAP);
        Map<String, String> nameMap = getDictMapping(SatCustomDictGlobalConstant.DATA_TRANS_SAT_NAME_MAP);
        // 数据库代号 -> 显示名称（卫星名称映射反转）
        Map<String, String> dbToDisplayMap = new HashMap<>();
        nameMap.forEach((excelName, dbCode) -> dbToDisplayMap.put(dbCode, excelName));

        // 2. 解析Excel
        List<ExcelRecord> excelRecords = parseExcel(in, startTime, endTime);
        Map<String, List<ExcelRecord>> excelRecordMap = excelRecords.stream()
                .collect(Collectors.groupingBy(ExcelRecord::getIdentifier, LinkedHashMap::new, Collectors.toList()));

        // 3. Excel标识映射为数据库代号（先代号映射，后名称映射，均未命中使用原始标识）
        Map<String, String> identifierDbCodeMap = new LinkedHashMap<>();
        excelRecordMap.keySet().forEach(identifier -> {
            String dbCode = codeMap.get(identifier);
            if (StrUtil.isBlank(dbCode)) {
                dbCode = nameMap.get(identifier);
            }
            identifierDbCodeMap.put(identifier, StrUtil.isNotBlank(dbCode) ? dbCode : identifier);
        });

        // 4. 查询数据库记录（时间范围外扩2分钟）
        List<BDataTransmissionTask> dbTasks = dataTransmissionTaskService.lambdaQuery()
                .ge(BDataTransmissionTask::getScheduledStartTime, startTime.minusMinutes(QUERY_BUFFER_MINUTES))
                .le(BDataTransmissionTask::getScheduledStartTime, endTime.plusMinutes(QUERY_BUFFER_MINUTES))
                .ge(BDataTransmissionTask::getScheduledEndTime, startTime.minusMinutes(QUERY_BUFFER_MINUTES))
                .le(BDataTransmissionTask::getScheduledEndTime, endTime.plusMinutes(QUERY_BUFFER_MINUTES))
                .list();

        // 按任务代号包含的卫星代号归类
        Map<String, List<BDataTransmissionTask>> dbRecordMap = new LinkedHashMap<>();
        for (BDataTransmissionTask task : dbTasks) {
            identifierDbCodeMap.forEach((identifier, dbCode) -> {
                if (StrUtil.isNotBlank(task.getCode()) && task.getCode().contains(dbCode)) {
                    dbRecordMap.computeIfAbsent(identifier, k -> new ArrayList<>()).add(task);
                }
            });
        }

        // 5. 地面站名称映射（b_station: id -> name）
        Map<Long, String> stationNameMap = new HashMap<>();
        Set<Long> stationIds = dbTasks.stream().map(BDataTransmissionTask::getStationId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        if (!stationIds.isEmpty()) {
            stationService.lambdaQuery().in(BStation::getId, stationIds).list()
                    .forEach(station -> stationNameMap.put(station.getId(), station.getName()));
        }

        // 6. 比对记录
        List<DataTransTaskVerifyVO.SatelliteStat> satelliteStats = new ArrayList<>();
        List<String> notFoundRecords = new ArrayList<>();
        List<String> extraDbRecords = new ArrayList<>();
        Set<String> allIdentifiers = new LinkedHashSet<>();
        allIdentifiers.addAll(excelRecordMap.keySet());
        allIdentifiers.addAll(dbRecordMap.keySet());

        for (String identifier : allIdentifiers) {
            List<ExcelRecord> excelList = excelRecordMap.getOrDefault(identifier, Collections.emptyList());
            List<BDataTransmissionTask> dbList = dbRecordMap.getOrDefault(identifier, Collections.emptyList());
            String displayName = dbToDisplayMap.getOrDefault(identifierDbCodeMap.get(identifier), identifier);
            satelliteStats.add(new DataTransTaskVerifyVO.SatelliteStat(displayName, excelList.size(), dbList.size()));

            // Excel记录 -> 数据库记录双向匹配（时间容差75秒）
            Set<Long> matchedDbIds = new HashSet<>();
            for (ExcelRecord excel : excelList) {
                boolean foundMatch = false;
                for (BDataTransmissionTask db : dbList) {
                    if (matchedDbIds.contains(db.getId())) {
                        continue;
                    }
                    if (Math.abs(Duration.between(db.getScheduledStartTime(), excel.getStartTime()).getSeconds()) <= MATCH_TOLERANCE_SECONDS
                            && Math.abs(Duration.between(db.getScheduledEndTime(), excel.getEndTime()).getSeconds()) <= MATCH_TOLERANCE_SECONDS) {
                        foundMatch = true;
                        matchedDbIds.add(db.getId());
                        break;
                    }
                }
                if (!foundMatch) {
                    notFoundRecords.add(String.format("卫星: %s, 站点: %s, 开始时间: %s, 结束时间: %s",
                            displayName, excel.getStationName(), excel.getStartTime(), excel.getEndTime()));
                }
            }
            for (BDataTransmissionTask db : dbList) {
                if (matchedDbIds.contains(db.getId())) {
                    continue;
                }
                extraDbRecords.add(String.format("卫星: %s, 站点: %s, 开始时间: %s, 结束时间: %s",
                        displayName, stationNameMap.getOrDefault(db.getStationId(), "未知站点"),
                        db.getScheduledStartTime(), db.getScheduledEndTime()));
            }
        }

        // 7. 生成摘要
        StringBuilder summary = new StringBuilder("处理结果摘要:\n");
        summary.append("Excel总记录数: ").append(excelRecords.size()).append("\n");
        summary.append("数据库总记录数: ").append(dbTasks.size()).append("\n");
        summary.append("各卫星记录统计:\n");
        satelliteStats.forEach(stat -> summary.append(stat.getSatelliteName())
                .append(": Excel=").append(stat.getExcelCount())
                .append(", DB=").append(stat.getDbCount()).append("\n"));
        if (!extraDbRecords.isEmpty()) {
            summary.append("\n数据库中的额外记录:\n");
            extraDbRecords.forEach(record -> summary.append(record).append("\n"));
        }

        // 8. 发送钉钉通知
        if (sendDingTalk) {
            StringBuilder msg = new StringBuilder(summary);
            if (!notFoundRecords.isEmpty()) {
                msg.append("\nExcel中未在数据库找到的记录:\n");
                notFoundRecords.forEach(record -> msg.append(record).append("\n"));
            }
            sendDingTalk(msg.toString());
        }

        DataTransTaskVerifyVO vo = new DataTransTaskVerifyVO();
        vo.setExcelTotal(excelRecords.size());
        vo.setDbTotal(dbTasks.size());
        vo.setSatelliteStats(satelliteStats);
        vo.setNotFoundRecords(notFoundRecords);
        vo.setExtraDbRecords(extraDbRecords);
        vo.setSummary(summary.toString());
        return vo;
    }

    @Override
    public Map<String, String> getSatelliteCodeMapping() {
        return getDictMapping(SatCustomDictGlobalConstant.DATA_TRANS_SAT_CODE_MAP);
    }

    @Override
    public void updateSatelliteCodeMapping(Map<String, String> mapping) {
        updateDictMapping(SatCustomDictGlobalConstant.DATA_TRANS_SAT_CODE_MAP, CODE_MAP_DICT_NAME, mapping);
    }

    @Override
    public Map<String, String> getSatelliteNameMapping() {
        return getDictMapping(SatCustomDictGlobalConstant.DATA_TRANS_SAT_NAME_MAP);
    }

    @Override
    public void updateSatelliteNameMapping(Map<String, String> mapping) {
        updateDictMapping(SatCustomDictGlobalConstant.DATA_TRANS_SAT_NAME_MAP, NAME_MAP_DICT_NAME, mapping);
    }

    /**
     * 解析Excel（优先使用卫星代号列，其次卫星名称列），并按时间范围过滤
     */
    private List<ExcelRecord> parseExcel(InputStream in, LocalDateTime startTime, LocalDateTime endTime) {
        ExcelReader reader = null;
        try {
            reader = ExcelUtil.getReader(in);
            List<Map<String, Object>> rows = reader.readAll();
            if (rows == null || rows.isEmpty()) {
                throw new InvalidParamException("Excel内容为空");
            }

            // 确定卫星标识列
            Set<String> headers = rows.getFirst().keySet();
            String satelliteColumn = headers.contains("卫星代号") ? "卫星代号"
                    : (headers.contains("卫星名称") ? "卫星名称" : null);
            if (satelliteColumn == null) {
                throw new InvalidParamException("Excel缺少[卫星代号]或[卫星名称]列");
            }

            List<ExcelRecord> records = new ArrayList<>();
            for (Map<String, Object> row : rows) {
                String identifier = Convert.toStr(row.get(satelliteColumn));
                Object startObj = row.get("开始时间");
                Object endObj = row.get("结束时间");
                if (StrUtil.isBlank(identifier) || startObj == null || endObj == null) {
                    continue;
                }
                LocalDateTime recordStart = Convert.toLocalDateTime(startObj);
                LocalDateTime recordEnd = Convert.toLocalDateTime(endObj);
                if (recordStart == null || recordEnd == null) {
                    continue;
                }
                // 时间范围过滤
                if (recordStart.isBefore(startTime) || recordEnd.isAfter(endTime)) {
                    continue;
                }
                String stationName = Convert.toStr(row.get("设备名称"), "未知设备");
                records.add(new ExcelRecord(identifier, recordStart, recordEnd, stationName));
            }
            return records;
        } catch (InvalidParamException e) {
            throw e;
        } catch (Exception e) {
            log.error("解析Excel出错: {}", e.getMessage(), e);
            throw new InvalidParamException("解析Excel出错: " + e.getMessage());
        } finally {
            if (reader != null) {
                reader.close();
            }
        }
    }

    /**
     * 读取字典映射配置，未配置时返回空Map
     */
    private Map<String, String> getDictMapping(String label) {
        DCustomDict dict = customDictService.lambdaQuery().eq(DCustomDict::getLabel, label).one();
        if (dict == null || StrUtil.isBlank(dict.getValue())) {
            return new HashMap<>();
        }
        return JacksonUtil.jsonToMap(dict.getValue(), String.class, String.class);
    }

    /**
     * 更新字典映射配置，不存在则新增
     */
    private void updateDictMapping(String label, String name, Map<String, String> mapping) {
        String value = JacksonUtil.toJsonString(mapping);
        DCustomDict dict = customDictService.lambdaQuery().eq(DCustomDict::getLabel, label).one();
        if (dict == null) {
            customDictService.save(new DCustomDict().setName(name).setLabel(label).setValue(value));
        } else {
            customDictService.lambdaUpdate().eq(DCustomDict::getLabel, label)
                    .set(DCustomDict::getValue, value).update();
        }
    }

    /**
     * 通过 RocketMQ -> 钉钉机器人链路发送核对结果
     */
    private void sendDingTalk(String message) {
        DingTalkMessage dingTalkMsg = new DingTalkMessage(SatSystemGlobalConstant.RAAN_ERROR_SATELLITE_ID,
                "数传圈次核对", message, DingTalkLogEnum.DATA_TRANS_MATCH_ERROR);
        rocketMQService.asyncSendOrderly(SatRocketMQGlobalConstant.TOPIC_DING_TALK_MSG
                .concat(String.valueOf(dingTalkMsg.getSatelliteId())), dingTalkMsg);
        log.info("数传圈次核对结果已发送至钉钉");
    }
}
