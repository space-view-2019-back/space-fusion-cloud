package com.ht.cloud.thread.algCalc;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.model.bo.WebSocketMessage;
import com.ht.cloud.model.bo.algCalc.ParamMappingItem;
import com.ht.cloud.model.bo.algCalc.ParamMappingReflectUtil;
import com.ht.cloud.model.dto.algorithmCalc.AlgorithmCalcDTO;
import com.ht.cloud.model.entity.BAlgorithmCalcRecord;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.model.entity.SAlgorithm;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.enums.TimeTypeEnum;
import com.ht.cloud.model.enums.WebSocketPushTypeEnum;
import com.ht.cloud.model.enums.algorithmCalc.AlgorithmCalcTypeEnum;
import com.ht.cloud.model.enums.algorithmCalc.AlgorithmResultTypeEnum;
import com.ht.cloud.model.enums.algorithmCalc.AlgorithmTypeEnum;
import com.ht.cloud.model.vo.algorithmCalc.FindAlgorithmVo;
import com.ht.cloud.model.vo.param.PushPackageDataVo;
import com.ht.cloud.model.vo.param.PushParamDataVo;
import com.ht.cloud.service.IBAlgorithmCalcRecordService;
import com.ht.cloud.service.IBParamDataService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.SpringUtil;
import com.sf.mq.service.IRocketMQService;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Data
@NoArgsConstructor
@Slf4j
public class ArgCalcBase {

    protected static int SCALE = 4;

    protected  IBParamDataService paramDataService;
    protected  IBAlgorithmCalcRecordService algorithmCalcRecordService;
    protected  IRedisService redisService;

    private  FindAlgorithmVo algorithmVo;
    private  List<ParamMappingItem> paramMappingItemList;

    private  StringBuilder calcProcessBuilder;

    private LocalDateTime paramEndTime ;
    private LocalDateTime paramStartTime ;

    private BigDecimal calcResult;

    /**
     * 帧级结果列表（QUERY_BATCH 模式下供子类按帧追加结果）。
     * 非空时 saveRecordAndPush 返回多帧结果；为空时兜底返回单条 calcResult。
     */
    protected List<BParamData> frameResultList = new ArrayList<>();

    /**
     * 计算类型
     */
    private AlgorithmCalcTypeEnum algorithmCalcType;

    /**
     * QUERY_BATCH 模式下由外部预加载并切分好的遥测数据。
     * key 为格式化后的卫星时间字符串，与 getParamData() 的分组 key 保持一致。
     * 非 null 且非空时，getParamData() 将直接返回此 Map 而不再查库。
     */
    private Map<String, List<BParamData>> preloadedParamData;

    /**
     * 当前遥测实际开始时间
     * 目前只有星上异常定位用到
     */
    private LocalDateTime telemetryActualStartTime;

    /**
     * 当前遥测实际结束时间
     * 目前只有星上异常定位用到
     */
    private LocalDateTime telemetryActualEndTime;

    public ArgCalcBase(AlgorithmCalcDTO calcDTO) {
        this.algorithmVo = calcDTO.getAlgorithmVo();
        this.paramStartTime = calcDTO.getParamStartTime();
        this.paramEndTime = calcDTO.getParamEndTime();
        this.algorithmCalcType = calcDTO.getAlgorithmCalcType();
        this.paramDataService = SpringUtil.getBean(IBParamDataService.class);
        this.algorithmCalcRecordService = SpringUtil.getBean(IBAlgorithmCalcRecordService.class);
        this.redisService = SpringUtil.getBean(IRedisService.class);
        paramMappingItemList = ParamMappingReflectUtil.parseMapping(algorithmVo.getParamMapping());
        calcProcessBuilder = new StringBuilder();
        this.preloadedParamData = calcDTO.getPreloadedParamData();
        this.telemetryActualStartTime = calcDTO.getTelemetryActualStartTime();
        this.telemetryActualEndTime = calcDTO.getTelemetryActualEndTime();
    }


    protected void addProcessBuilder(String calcInfo) {
        calcProcessBuilder.append(calcInfo).append("\n");
    }

    /**
     * QUERY_BATCH 模式下按帧追加结果，自动带上该帧真实星上时间。
     * NORMAL 模式不应调用此方法。
     */
    protected void addFrameResult(LocalDateTime frameTime, BigDecimal result) {
        frameResultList.add(generateParamData(algorithmVo, result, frameTime));
    }

    /**
     * QUERY_BATCH 模式下按帧追加结果，直接复用原始遥测帧的 satelliteTime Timestamp。
     * 避免 LocalDateTime 往返导致的时区偏移，保证与遥测原值时间 key 一致。
     */
    protected void addFrameResult(java.sql.Timestamp frameTime, BigDecimal result) {
        frameResultList.add(generateParamData(algorithmVo, result, frameTime));
    }

    protected List<BParamData> saveRecordAndPush() {
        // 正常计算才保存
        LocalDateTime createTime = LocalDateTime.now();
        if(AlgorithmCalcTypeEnum.NORMAL.equals(this.algorithmCalcType)) {
            log.info("计算结果为{}：过程  ： {}", calcResult.toPlainString(), calcProcessBuilder);
            BAlgorithmCalcRecord algorithmCalcRecord = new BAlgorithmCalcRecord();
            algorithmCalcRecord.setCalcResult(calcResult);
            algorithmCalcRecord.setCalcProcessData(calcProcessBuilder.toString());
            algorithmCalcRecord.setAlgorithmId(getAlgorithmVo().getAlgorithmId());
            algorithmCalcRecord.setSatelliteId(algorithmVo.getSatelliteId());
            algorithmCalcRecord.setAlgorithmType(getAlgorithmVo().getAlgorithmType());
            algorithmCalcRecord.setCreateTime(createTime);
            algorithmCalcRecord.setCalcDate(LocalDate.now());
            algorithmCalcRecord.setAlgorithmSatelliteId(getAlgorithmVo().getAlgorithmSatelliteId());
            this.algorithmCalcRecordService.save(algorithmCalcRecord);
        }
        // 页面查询计算和缓存给实时，都组装
        if(AlgorithmCalcTypeEnum.QUERY_BATCH.equals(this.algorithmCalcType)){
            createTime = getParamEndTime();
        }
        BParamData calcParamData = generateParamData(algorithmVo, calcResult, createTime);

        // 正常计算才缓存给实时和推送
        if(AlgorithmCalcTypeEnum.NORMAL.equals(this.algorithmCalcType)) {
            redisService.hSet(SatRedisGlobalConstant.HASH_SMC_ALGORITHM_CALC_PARAM, String.valueOf(getAlgorithmVo().getAlgorithmSatelliteId()), JacksonUtil.toJsonString(calcParamData));
            pushMessage(calcParamData, String.valueOf(algorithmVo.getAlgorithmSatelliteId()), createTime);
            return new ArrayList<>(List.of(calcParamData));
        }
        // QUERY_BATCH：有帧级结果就返回多帧，否则兜底单条
        // frameResultList 是 QUERY_BATCH 专属概念，显式判断类型避免其他模式误入
        if (AlgorithmCalcTypeEnum.QUERY_BATCH.equals(this.algorithmCalcType) && !frameResultList.isEmpty()) {
            return new ArrayList<>(frameResultList);
        }
        return new ArrayList<>(List.of(calcParamData));
    }

    public static void pushMessage(BParamData calcParamData, String target, LocalDateTime createTime) {
        // 给订阅者推送消息

        // 1. 构建推送的包数据（和 pushLastParam 中 CUSTOM_PACKAGE 分支保持一致的结构）
        PushPackageDataVo pushPackageDataVo = new PushPackageDataVo();
        pushPackageDataVo.setParamDataList(List.of(PushParamDataVo.makeVoForPushMsg(calcParamData)));
        pushPackageDataVo.setPackageId(calcParamData.getPackageId());  // AlgorithmTypeEnum.getPackageId()
        pushPackageDataVo.setInsertTime(DateUtil.toTimestamp(createTime));

        // 2. 构建 WebSocketMessage，类型为 CUSTOM_PACKAGE
        //    target = algorithmSatelliteId（字符串），客户端订阅时 paramsSet 里存的就是这个 ID
        WebSocketMessage webSocketMsg = new WebSocketMessage(
                WebSocketPushTypeEnum.ALGORITHM,
                target,
                pushPackageDataVo
        );
        // 3. 通过 RocketMQ 发送到 WebSocket 推送 topic
        IRocketMQService rocketMQService = SpringUtil.getBean(IRocketMQService.class);
        rocketMQService.asyncSendOrderly(
                SatRocketMQGlobalConstant.TOPIC_WEBSOCKET_PUSH_MSG,
                webSocketMsg
        );
    }

    public static BParamData generateParamData(FindAlgorithmVo algorithmVo, BigDecimal calcResult, LocalDateTime createTime) {
        // 转发到 Timestamp 重载，避免重复实现 paramValueDetail / packageId / paramValue 等逻辑
        return generateParamData(algorithmVo, calcResult, DateUtil.toTimestamp(createTime));
    }

    /**
     * 直接使用原始遥测帧的 satelliteTime Timestamp 构造结果，避免 LocalDateTime 往返导致时区偏移。
     * 用于 QUERY_BATCH 多帧场景，保证与遥测原值的时间 key 完全一致。
     * LocalDateTime 重载最终也走此实现。
     */
    public static BParamData generateParamData(FindAlgorithmVo algorithmVo, BigDecimal calcResult, Timestamp satelliteTime) {
        BParamData paramData = new BParamData();
        paramData.setParamId(algorithmVo.getAlgorithmSatelliteId());
        paramData.setRawValue(calcResult.stripTrailingZeros().toPlainString());
        if(AlgorithmResultTypeEnum.TRANSLATION.equals(algorithmVo.getAlgorithmResultType())) {
            String algorithmResultDesc = algorithmVo.getAlgorithmResultDesc() + "|99-遥测不匹配";
            // paramMapping 判断不为空并且包含|，按照竖线分割，按照0-平衡（不亏电）|3-不平衡（亏电）|5-xxx获取参数值
            Map<String, String> mappingMap = SAlgorithm.parseParamMappingOptions(algorithmResultDesc);
            String paramValueDetail = Objects.nonNull(mappingMap) ? mappingMap.get(String.valueOf(calcResult.stripTrailingZeros())) : String.valueOf(calcResult);
            paramData.setParamValueDetail(paramValueDetail);
        } else if (AlgorithmResultTypeEnum.ORIGINAL_VALUE.equals(algorithmVo.getAlgorithmResultType())){
            if(AlgorithmTypeEnum.getOrbitAlgorithmTypeList().contains(algorithmVo.getAlgorithmType())){
                String algorithmResultDesc = algorithmVo.getAlgorithmResultDesc(); // 单位
                paramData.setParamValueDetail(AlgorithmTypeEnum.orbitParamExtractValueWithUnit(algorithmResultDesc, calcResult));
            } else {
                paramData.setParamValueDetail(calcResult.stripTrailingZeros().toPlainString());
            }
        }
        paramData.setPackageId(AlgorithmTypeEnum.getPackageId());
        paramData.setParamValue(calcResult.stripTrailingZeros().doubleValue());
        paramData.setSatelliteTime(satelliteTime);
        paramData.setInsertTime(satelliteTime);
        return paramData;
    }

    protected Map<String, List<BParamData>> getParamData(List<TelemetryTypeEnum> telemetryTypeList){
        // QUERY_BATCH 模式下优先使用外部预加载好的数据，避免重复查库
        if (AlgorithmCalcTypeEnum.QUERY_BATCH.equals(this.algorithmCalcType)
                && CollectionUtil.isNotEmpty(preloadedParamData)) {
            addProcessBuilder(String.format("使用预加载遥测数据：卫星%s,时间范围%s~%s(%s)",
                    algorithmVo.getSatelliteId(),
                    LocalDateTimeUtil.formatNormal(getParamStartTime()),
                    LocalDateTimeUtil.formatNormal(getParamEndTime()),
                    telemetryTypeList.stream().map(TelemetryTypeEnum::getDesc).toList()));
            return preloadedParamData;
        }
        // 实时查询（NORMAL / 无预加载数据时兜底）
        Long[] paramIds = ParamMappingReflectUtil.resolveParamIds(paramMappingItemList, algorithmVo.getSatelliteId());
        List<BParamData> paramDatas = paramDataService.queryFromPackage(
                paramIds,
                TimeTypeEnum.SATELLITE_TIME,
                telemetryTypeList.toArray(new TelemetryTypeEnum[0]),
                false,
                getParamStartTime(), getParamEndTime());
        addProcessBuilder(String.format("查找卫星参数：%s,时间范围%s~%s(%s)",algorithmVo.getSatelliteId(), LocalDateTimeUtil.formatNormal(getParamStartTime()),LocalDateTimeUtil.formatNormal(getParamEndTime()),telemetryTypeList.stream().map(TelemetryTypeEnum::getDesc).toList()));
        if(CollectionUtil.isEmpty(paramDatas)){
            throw  new InvalidParamException("未匹配到遥测参数");
        }
        // 按卫星时间分组，同一时刻的多个参数构成一条采样记录
        return paramDatas.stream()
                .collect(Collectors.groupingBy(item -> DateUtil.formatByDefault(item.getSatelliteTime())));
    }

    protected void initData(){

    }
    protected void runArgCalc(){

    }

    public void setParamTime(LocalDateTime paramStartTime, LocalDateTime paramEndTime) {
        this.paramEndTime = paramEndTime;
        this.paramStartTime = paramStartTime;
    }

    public List<BParamData> runCalc() {
        try{
            initData();
            runArgCalc();
            return  saveRecordAndPush();
        }catch (Exception e){
            log.error("算法计算异常{}",getAlgorithmVo().getAlgorithmType().getDesc(),e);
        }
        setCalcResult(BigDecimal.valueOf(99));
        return saveRecordAndPush();
    }
}
