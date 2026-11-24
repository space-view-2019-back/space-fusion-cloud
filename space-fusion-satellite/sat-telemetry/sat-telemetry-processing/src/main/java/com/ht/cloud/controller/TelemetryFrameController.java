package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.IoUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.constant.SatCustomDictGlobalConstant;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.factory.TelemetryFrameFactory;
import com.ht.cloud.model.bo.FrameExtract;
import com.ht.cloud.model.bo.FramePlaybackConfig;
import com.ht.cloud.model.bo.ParseDatConfig;
import com.ht.cloud.model.bo.TelemetryFrameDataMessage;
import com.ht.cloud.model.dto.bds.ReceiveBdsFrameDTO;
import com.ht.cloud.model.dto.frame.QueryFrameDto;
import com.ht.cloud.model.dto.telemetry.QueryFrameTdPageDTO;
import com.ht.cloud.model.entity.BFrameData;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BTelemetryPlan;
import com.ht.cloud.model.enums.DelayFlagEnum;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.enums.TimeTypeEnum;
import com.ht.cloud.model.vo.FrameUnpackResult;
import com.ht.cloud.model.vo.ShowAlnesPushChannel;
import com.ht.cloud.model.vo.TelemetryParseConfig;
import com.ht.cloud.model.vo.UpdateAlnesPushChannel;
import com.ht.cloud.model.vo.frame.FrameQualityDataVo;
import com.ht.cloud.model.vo.frame.FrameTotalVo;
import com.ht.cloud.model.vo.frame.ShowFrameVo;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IBTelemetryPlanService;
import com.ht.cloud.service.ITDBFrameDataService;
import com.ht.cloud.startup.ParamDataPusher;
import com.ht.cloud.telemetry.FrameQualityData;
import com.ht.cloud.telemetry.frame.BaseTelemetryFrame;
import com.ht.cloud.telemetry.frame.RegularTelemetryFrame;
import com.ht.cloud.thread.CanFrameHandleThread;
import com.ht.cloud.thread.DataTransPackageThread;
import com.ht.cloud.thread.TelemetryPlaybackThread;
import com.ht.cloud.utils.*;
import com.sf.api.feign.SatBasicFeignService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.utils.*;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.sf.mq.service.IRocketMQService;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;


/**
 * 遥测帧接口
 */
@Slf4j
@RestController
@RequestMapping("/telemetryFrame")
@SatPermission(apiDesc = "遥测帧接口", satellite = true)
public class TelemetryFrameController {

    @Autowired
    private IRocketMQService rocketMQService;

    @Autowired
    private ITDBFrameDataService tdFrameDataService;

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBTelemetryPlanService telemetryPlanService;

    @Autowired
    private SatBasicFeignService basicFeignService;


    /**
     * 获取遥测帧统计信息。
     * <p>
     * 根据给定的查询条件（遥测计划ID和卫星ID），检索指定卫星的遥测帧数据统计信息。
     * 如果圈次不存在或实际开始时间为空，则返回空统计结果。
     * 否则，根据实际或计划的开始/结束时间查询帧数据，并统计总帧数、有效帧数和错误帧数。
     * </p>
     *
     * @param queryFrameDto 包含遥测计划ID和卫星ID的查询参数对象
     * @return 包含遥测帧统计信息的响应对象，包括总帧数、有效帧数和错误帧数
     */
    @SatPermission(apiDesc = "获取遥测帧统计信息", satellite = true)
    @PostMapping(value = "/getFrameTotal")
    public CommonResponse<FrameTotalVo> getFrameTotal(@RequestBody @Valid QueryFrameDto queryFrameDto) {
        BTelemetryPlan telemetryPlan = this.telemetryPlanService.lambdaQuery()
                .eq(BTelemetryPlan::getId, queryFrameDto.getTelemetryPlanId())
                .eq(BTelemetryPlan::getSatelliteId, queryFrameDto.getSatelliteId()).one();
        /* 若圈次不存在，返回空数据 */
        if (ObjectUtil.isNull(telemetryPlan)) {
            return CommonResponse.validateError("测控圈次不存在!");
        }
        FrameTotalVo qualityTotalVo = new FrameTotalVo();
        if (ObjectUtil.isNull(telemetryPlan.getActualStartTime())) {
            return CommonResponse.success(qualityTotalVo);
        }

        LocalDateTime actualStartTime = telemetryPlan.getActualStartTime();
        LocalDateTime queryStartTime = ObjectUtil.isEmpty(actualStartTime) ? telemetryPlan.getScheduledStartTime().minusMinutes(5) : actualStartTime;
        LocalDateTime actualEndTime = telemetryPlan.getActualEndTime();
        LocalDateTime queryEndTime = ObjectUtil.isEmpty(actualEndTime) ? telemetryPlan.getScheduledEndTime().plusMinutes(5) : actualEndTime;
        List<BFrameData> frameDataList = this.tdFrameDataService.query(
                telemetryPlan.getSatelliteId(), telemetryPlan.getId(),
                TimeTypeEnum.INSERT_TIME, false,
                queryStartTime, queryEndTime);

        qualityTotalVo.setTotalCount((long) frameDataList.size());
        qualityTotalVo.setRightCount(frameDataList.stream().filter(BFrameData::getValid).count());
        qualityTotalVo.setErrorCount(frameDataList.size() - qualityTotalVo.getRightCount());

        return CommonResponse.success(qualityTotalVo);
    }

    /**
     * 查询遥测帧质量数据。
     * <p>
     * 根据提供的遥测计划ID和卫星ID，检索指定圈次的遥测帧质量数据。
     * 如果圈次不存在或开始时间为空，则返回空结果。
     * 如果缓存中存在对应的遥测帧数据，则直接从缓存获取；否则从数据库查询，并在过境完毕后将数据存入缓存。
     * 该方法会遍历每秒的数据点，并统计有效帧数、错误帧数和缺失帧数。
     * 最后，按时间顺序返回帧质量数据的时间序列列表。
     * </p>
     *
     * @param queryFrameDto 包含遥测计划ID和卫星ID的查询参数对象
     * @return 包含帧质量数据的响应对象，包括时间序列、有效帧数、错误帧数和缺失帧数的列表
     */
    @SatPermission(apiDesc = "查询遥测帧质量数据", satellite = true)
    @PostMapping("/queryFrameQualityData")
    public CommonResponse<FrameQualityDataVo> queryFrameQualityData(@RequestBody @Valid QueryFrameDto queryFrameDto) {
        /* 若圈次不存在，返回空数据 */
        FrameQualityDataVo frameQualityDataVo = new FrameQualityDataVo();
        BTelemetryPlan telemetryPlan = this.telemetryPlanService.lambdaQuery()
                .eq(BTelemetryPlan::getId, queryFrameDto.getTelemetryPlanId())
                .eq(BTelemetryPlan::getSatelliteId, queryFrameDto.getSatelliteId()).one();

        if (ObjectUtil.isNull(telemetryPlan)
                || ObjectUtil.isNull(telemetryPlan.getActualStartTime())) {
            return CommonResponse.success(frameQualityDataVo);
        }

        /* 获取圈次遥测帧数据 */
        // 判断Redis中是否存在对应圈次的遥测帧缓存
        List<BFrameData> frameDataList = CacheManager.getTaskFrameDataList(queryFrameDto.getTelemetryPlanId());
        if (frameDataList == null) {
            LocalDateTime actualEndTime = telemetryPlan.getActualEndTime();
            boolean passing = ObjectUtil.isEmpty(actualEndTime);
            LocalDateTime queryEndTime = passing ? telemetryPlan.getScheduledEndTime().plusMinutes(5) : actualEndTime;
            frameDataList = this.tdFrameDataService.query(queryFrameDto.getSatelliteId(), telemetryPlan.getId(), TimeTypeEnum.INSERT_TIME, false, telemetryPlan.getActualStartTime(), queryEndTime);
            if (!passing && CollectionUtil.isNotEmpty(frameDataList)) {
                // 如果过境完毕，将查询出的数据存入Redis缓存中，作为热点数据
                CacheManager.cacheTaskFrameDataList(queryFrameDto.getTelemetryPlanId(), frameDataList);
            }
        }

        if (CollectionUtil.isEmpty(frameDataList)) {
            return CommonResponse.success(frameQualityDataVo);
        }

        /* 补全时间段内缺失时间 */
        Map<String, List<BFrameData>> insertTimeFrameDatasMap = frameDataList.stream()
                .collect(Collectors.groupingBy(e -> DateUtil.formatByDefault(e.getInsertTime())));
        List<FrameQualityData> resultList = new ArrayList<>();
        LocalDateTime lastOneTime = DateUtil.toLocalDateTime(frameDataList.get(frameDataList.size() - 1).getInsertTime());
        LocalDateTime currentTime = telemetryPlan.getActualStartTime();
        long seconds = Duration.between(currentTime, lastOneTime).getSeconds();

        for (int i = 0; i <= seconds; i++) {
            List<BFrameData> frameDatas = insertTimeFrameDatasMap.get(DateUtil.formatByDefault(currentTime));

            FrameQualityData frameQualityData = new FrameQualityData(currentTime, 0, 0, 0);
            if (CollectionUtil.isEmpty(frameDatas)) { /* 对应时间无遥测帧数据 */
                frameQualityData.addEmptyCount();
                resultList.add(frameQualityData);
            } else { /* 对应时间包含遥测帧数据 */
                frameDatas.forEach(e -> {
                    if (e.getValid()) {
                        frameQualityData.addRightCount();
                    } else {
                        frameQualityData.addWrongCount();
                    }
                });
                resultList.add(frameQualityData);
            }
            currentTime = currentTime.plusSeconds(1);
        }
        /*
         * let timeArr = []
         * let rightArr = []
         * let wrongArr = []
         * let emptyArr = []
         */
        List<String> timeList = new ArrayList<>();
        List<Integer> rightCountList = new ArrayList<>();
        List<Integer> wrongCountList = new ArrayList<>();
        List<Integer> emptyCountList = new ArrayList<>();

        resultList.forEach(item -> {
            timeList.add(DateUtil.formatByDefault(item.getCurrent()));
            rightCountList.add(item.getRightCount());
            wrongCountList.add(item.getWrongCount());
            emptyCountList.add(item.getEmptyCount());
        });

        frameQualityDataVo.setTimeList(timeList);
        frameQualityDataVo.setRightCountList(rightCountList);
        frameQualityDataVo.setWrongCountList(wrongCountList);
        frameQualityDataVo.setEmptyCountList(emptyCountList);
        return CommonResponse.success(frameQualityDataVo);
    }


    /**下面是回放的接口***/

    /**
     * 回放遥测帧字符串数据。
     * <p>
     * 根据提供的卫星ID和遥测帧数据（以十六进制字符串形式），解析并回放遥测数据。
     * 如果数据为空或未匹配到遥测帧，则返回错误提示。
     * 否则，按卫星帧类型使用相应的正则表达式解析帧数据，将匹配到的帧数据发送至消息队列进行遥测解析和回放。
     * </p>
     *
     * @param config 包含卫星ID和十六进制帧数据的回放配置对象
     * @return 回放状态的响应对象，包含成功或错误消息
     */
    @SatPermission(apiDesc = "字符串回放遥测帧", satellite = true)
    @PostMapping("/playBackByString")
    public CommonResponse<?> playBackByString(@RequestBody FramePlaybackConfig config) {
        String hexData = config.getHexData();
        if (StrUtil.isEmpty(hexData)) {
            return CommonResponse.error("待回放数据为空！");
        }
        Long satelliteId = config.getSatelliteId();
        BSatellite satellite = this.satelliteService.getById(satelliteId);
        List<String> telemetryFrameList = new ArrayList<>();
        Pattern pattern;
        /* 如果属于常规帧，则使用正则表达式匹配帧数据 */
        if (BSatellite.FrameTypeEnum.REGULAR.equals(satellite.getFrameType())) {
            pattern = Pattern.compile(satellite.getRegularFrameParseConfig().getFrameRegex());
        } else {
            pattern = CacheManager.getAlnesPkgPattern(satelliteId);
        }
        Matcher matcher = pattern.matcher(hexData);
        while (matcher.find()) {
            telemetryFrameList.add(matcher.group());
        }

        /* 校验帧数据是否存在 */
        if (CollectionUtil.isEmpty(telemetryFrameList)) {
            return CommonResponse.error("传入数据中不存在遥测帧数据！");
        }
        /* 遥测解析 */
        callMqTelemetryFrame(satelliteId, telemetryFrameList, config);
        return CommonResponse.success(String.format("正在回放：%s，共 %s 帧 ", satellite.getCnName(), telemetryFrameList.size()));
    }

    private void callMqTelemetryFrame(Long satelliteId, List<String> telemetryFrameList, FramePlaybackConfig playBackConfig) {
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            for (String telemetryFrame : telemetryFrameList) {
                TelemetryFrameDataMessage tcpData = new TelemetryFrameDataMessage(satelliteId, HexUtil.hexToBytes(telemetryFrame), playBackConfig.getParseConfig());
                try {
                     TelemetryFrameFactory.makeTelemetryFrame(tcpData).unpack();

                    /* 修改为走MQ，避免阻塞(区分CAN数据和实时遥测) */
                     if (TelemetryParseConfig.DataTypeEnum.REALTIME.equals(playBackConfig.getParseConfig().dataTypeEnum)) {
                         rocketMQService.syncSendOrderly(SatRocketMQGlobalConstant.TOPIC_TELEMETRY_FRAME_DATA_MSG.concat(satelliteId.toString()), tcpData);
                     } else {
                         rocketMQService.syncSendOrderly(SatRocketMQGlobalConstant.TOPIC_TCP_CAN_DATA_MSG, tcpData);
                     }

                } catch (Exception e) {
                    log.error("遥测帧解析异常", e);
                }
                ThreadUtil.safeSleep(playBackConfig.getInterval());
            }
        });
    }

    /**
     * 通过Dat文件路径回放遥测帧数据。
     * <p>
     * 根据提供的Dat文件路径读取文件内容，将其转换为十六进制字符串并调用字符串回放方法进行回放。
     * 如果配置中指定删除源文件，则在读取后删除该文件。
     * 若文件读取或回放过程中发生异常，返回错误消息。
     * </p>
     *
     * @param config 包含Dat文件路径和可选删除文件标记的回放配置对象
     * @return 回放状态的响应对象，包含成功或错误消息
     */
    @SatPermission(apiDesc = "通过Dat文件路径回放遥测帧数据", satellite = true)
    @PostMapping("/playBackByDat")
    public CommonResponse<?> playbackByDat(@RequestBody FramePlaybackConfig config) {
        try {
            byte[] bytes = FileUtil.readBytes(config.getFilePath());
            config.setHexData(ByteUtil.toHex(bytes));
            if (ObjectUtil.isNotNull(config.getRemoveSourceFile())
                    && config.getRemoveSourceFile()) {
                FileUtil.del(config.getFilePath());
            }
            return playBackByString(config);
        } catch (Exception e) {
            e.printStackTrace();
            return CommonResponse.error("遥测帧回放失败！");
        }
    }


    /**
     * 通过远程文件回放遥测帧数据
     *
     * @param file            文件流
     * @param interval        回放间隔
     * @param healthCheck     是否参数健康判读
     * @param pushByWebsocket 是否WebSocket推送
     * @param insertTime      插入时间（yyyy-MM-dd HH:mm:ss）
     * @return
     */
    @SatPermission(apiDesc = "通过远程文件回放遥测帧数据", satellite = true)
    @PostMapping("/playBackByRemoteFile")
    public CommonResponse<?> playBackByRemoteFile(@RequestParam MultipartFile file,
                                                  @RequestParam Integer interval,
                                                  @RequestParam boolean healthCheck,
                                                  @RequestParam boolean pushByWebsocket,
                                                  @RequestParam String insertTime) {
        LocalDateTime checkTime = null;
        try {
            checkTime = LocalDateTimeUtil.parse(insertTime, DatePattern.NORM_DATETIME_PATTERN);
        } catch (Exception e) {
            e.printStackTrace();
            return CommonResponse.error("文件解析失败！");
        }
        CommonResponse<FrameExtract> extractRet = extractFileData(file);
        if (!extractRet.isStatus()) {
            return extractRet;
        }
        FrameExtract frameExtract = extractRet.getInfo();
        TelemetryParseConfig parseConfig = new TelemetryParseConfig(IdUtil.getSnowflakeNextId(),
                Timestamp.from(checkTime.atZone(ZoneId.of("Asia/Shanghai")).toInstant()),
                TelemetryParseConfig.DataTypeEnum.PLAYBACK);
        parseConfig.setSendToHealthCheckQueue(healthCheck);
        parseConfig.setPushByWebsocket(pushByWebsocket);
        FramePlaybackConfig config = FramePlaybackConfig.makeStringConfig(frameExtract.getSatellite().getId(), frameExtract.getHexData(), interval, parseConfig);
        return playBackByString(config);
    }


    /**
     * 提取并导出AIT遥测帧数据。
     * <p>
     * 从上传的文件中提取遥测帧数据并根据卫星的帧解析规则进行匹配提取。
     * 将匹配到的遥测帧数据写入一个.dat文件并通过HTTP响应导出。
     * </p>
     *
     * @param file     上传的包含遥测数据的文件
     * @param response HTTP响应对象，用于返回提取后的.dat文件
     * @return 提取状态的响应对象，包含成功或错误消息
     */
    @SatPermission(apiDesc = "提取并导出AIT遥测帧数据", satellite = true)
    @PostMapping("/aitFrameExtract")
    public CommonResponse<?> aitFrameExtract(@RequestParam MultipartFile file, HttpServletResponse response) {
        CommonResponse<FrameExtract> extractRet = extractFileData(file);
        if (!extractRet.isStatus()) {
            return extractRet;
        }
        FrameExtract frameExtract = extractRet.getInfo();
        Pattern pattern = Pattern.compile(frameExtract.getSatellite().getRegularFrameParseConfig().getFrameRegex());
        Matcher matcher = pattern.matcher(frameExtract.getHexData());
        AtomicInteger frameCount = new AtomicInteger();
        StringBuilder frameBuilder = new StringBuilder();
        while (matcher.find()) {
            frameCount.incrementAndGet();
            frameBuilder.append(matcher.group());
        }
        /* 校验帧数据是否存在 */
        if (frameCount.get() < 0) {
            return CommonResponse.error("传入数据中不存在遥测帧数据！");
        }
        log.info("{}#提取到遥测帧#{}", frameExtract.getSatellite().getCnName(), frameCount.get());
        String tempName = frameExtract.getSatellite().getEnName() + "_" + UUID.randomUUID() + ".dat";
        writeFile(response, tempName, frameBuilder);
        return CommonResponse.success();
    }

    private void writeFile(HttpServletResponse response, String fileName, StringBuilder frameBuilder) {
        try {
            String utfName = URLEncoder.encode(fileName, "UTF-8");
//            response.setContentType("application/vnd.ms-excel;charset=UTF-8");
            response.setHeader("Content-Disposition", "attachment;filename=" + utfName);
            response.setHeader("File-Name", utfName);
            response.setHeader("Output-Stream", Boolean.TRUE.toString());
            response.setHeader("Access-Control-Expose-Headers", "Content-Disposition,File-Name");
            ServletOutputStream outputStream = response.getOutputStream();
            outputStream.write(HexUtil.hexToBytes(frameBuilder.toString()));
            outputStream.close();
        } catch (IOException e) {
           throw new InvalidParamException(e.getMessage());
        }

    }

    private CommonResponse<FrameExtract> extractFileData(MultipartFile file) {
        String syncCode = "1ACFFC1D", hexData = null;
        try {
            hexData = ByteUtil.toHex(IoUtil.readBytes(file.getInputStream()));
        } catch (Exception e) {
            e.printStackTrace();
            return CommonResponse.error("文件解析失败！");
        }
        if (StrUtil.isEmpty(hexData)) {
            return CommonResponse.error("文件过小");
        }
        String frameData = hexData.substring(0, 1024 * 2);
        int syncIdx = frameData.lastIndexOf(syncCode);
        if (syncIdx < 0) {
            return CommonResponse.error("文件不规范");
        }
        syncIdx = syncIdx + syncCode.length();
        String signCode = frameData.substring(syncIdx, syncIdx + 4);
        BSatellite curSat = null;
        List<BSatellite> satelliteList = satelliteService.lambdaQuery().eq(BSatellite::getStatus, Boolean.TRUE)
                .eq(BSatellite::getFrameType, BSatellite.FrameTypeEnum.REGULAR)
                .isNotNull(BSatellite::getSignCode).list();
        for (BSatellite satellite : satelliteList) {
            if (satellite.getSignCode().equals(signCode)) {
                curSat = satellite;
                break;
            }
        }
        if (ObjectUtil.isNull(curSat)) {
            return CommonResponse.error("未适配到卫星进行解析");
        }
        return CommonResponse.success(new FrameExtract(hexData, curSat));
    }


    /**
     * 回放OBS存储中的遥测DAT文件。
     * <p>
     * 根据OBS文件路径，将遥测DAT文件下载到临时路径，并异步调用 `playbackByDat` 方法进行数据回放。
     * 如果下载失败，返回错误消息；否则返回回放开始的状态信息。
     * </p>
     *
     * @param parseDatConfig 包含OBS文件路径、存储桶名称等信息的回放配置对象
     * @return 回放状态的响应对象，包含成功或错误消息
     */
    @SatPermission(apiDesc = "回放OBS存储中的遥测DAT文件", satellite = true)
    @PostMapping("/playBackObsDat")
    public CommonResponse<?> playbackObsDat(@RequestBody  @Valid ParseDatConfig parseDatConfig) {
        parseDatConfig.setSatelliteId(CacheManager.getObsPathSatInfo(parseDatConfig.getObsFilePath()));
        ParamDataPusher.singleThreadPool.execute(new CanFrameHandleThread(parseDatConfig));
        return CommonResponse.success("开始回放》》" + parseDatConfig.getObsFilePath());
    }


    /**
     * 启动或检查圈次遥测数据回放。
     * <p>
     * 根据提供的圈次信息（遥测计划ID和卫星ID），启动或检查当前用户的遥测回放线程。
     * 如果该用户已存在正在进行的回放线程，则返回确认消息和加密密钥；
     * 否则，启动新的遥测回放线程。
     * 如果圈次不存在或尚未开始，则返回相应的错误消息。
     * </p>
     *
     * @param queryFrameDto 包含遥测计划ID和卫星ID的查询参数对象
     * @return 回放状态的响应对象，包含成功消息、确认消息或错误消息
     */
    @SatPermission(apiDesc = "启动或检查圈次遥测数据回放", satellite = true)
    @PostMapping("/telemetryPlayback")
    public CommonResponse<String> telemetryPlayback(@RequestBody @Valid QueryFrameDto queryFrameDto) {
        String threadKey = SatStpUtil.getLoginId().toString();
        TelemetryPlaybackThread telemetryPlaybackThread = CacheManager.getTelemetryPlaybackThreadMap().get(threadKey);
        if (ObjectUtil.isNotNull(telemetryPlaybackThread)) {
            String aesKey = AESUtil.encrypt(System.currentTimeMillis() + threadKey);
            return CommonResponse.operationConfirm("正在回放" + telemetryPlaybackThread.getTelemetryPlan().getCode(), aesKey);
        }
        BTelemetryPlan telemetryPlan = this.telemetryPlanService.lambdaQuery()
                .eq(BTelemetryPlan::getId, queryFrameDto.getTelemetryPlanId())
                .eq(BTelemetryPlan::getSatelliteId, queryFrameDto.getSatelliteId()).one();
        /* 若圈次不存在，返回空数据 */
        if (ObjectUtil.isNull(telemetryPlan)) {
            return CommonResponse.validateError("telemetryPlanId!");
        }
        if (ObjectUtil.isNull(telemetryPlan.getActualStartTime())) {
            return CommonResponse.validateError("圈次未开始，无遥测帧!");
        }
        telemetryPlaybackThread = new TelemetryPlaybackThread(SatStpUtil.getLoginInfo(), telemetryPlan);
        VirtualThreadExecutorSingleton.getInstance().execute(telemetryPlaybackThread);
        return CommonResponse.success();
    }


    /**
     * 获取卫星当前解析帧星时
     *
     * @param satelliteId 卫星id
     * @param delay       延遥标识，true-延遥 false-实遥
     */
    @SatPermission(apiDesc = "获取卫星当前解析帧星时", satellite = true)
    @PostMapping("/getSatelliteTime")
    public CommonResponse<String> getSatelliteTime(Long satelliteId, Long taskId, Boolean delay) {
        Timestamp satelliteTime = CacheManager.getSatelliteTime(satelliteId, taskId, DelayFlagEnum.getEnum(delay));
        if(ObjectUtil.isNotNull(satelliteTime)){
            String formattedTime = DateUtil.format(satelliteTime, "yyyy-MM-dd HH:mm:ss.SSS");
            return CommonResponse.success(formattedTime);
        }
        return null;
    }

    /**
     * 根据遥测帧表获取里指定星时最近的数据星时
     */
    @SatPermission(apiDesc = "根据遥测帧表获取里指定星时最近的数据星时", satellite = true)
    @PostMapping("/queryLatestSatelliteTime")
    public CommonResponse<LocalDateTime> queryLatestSatelliteTime(Long satelliteId, TelemetryTypeEnum[] typeEnums, LocalDateTime t0) {
        BFrameData bFrameData = tdFrameDataService.queryLatestSatelliteTime(satelliteId, typeEnums, t0);
        if (bFrameData == null) {
            return CommonResponse.error("不存在指定时间段数据");
        }
        return CommonResponse.success(DateUtil.toLocalDateTime(bFrameData.getSatelliteTime()));
    }

    /**
     * 查询遥测帧数据。
     * <p>
     * 根据提供的查询条件，分页查询遥测帧数据并返回结果。系统会使用查询条件进行数据过滤，并返回符合条件的遥测帧信息。
     * </p>
     *
     * @param query 查询条件，包括分页信息及其它过滤条件
     * @return 返回包含遥测帧数据的分页结果响应对象
     */
    @SatPermission(apiDesc = "查询遥测帧数据", satellite = true)
    @PostMapping("/listPage")
    public CommonResponse<Page<ShowFrameVo>> listPage(@Valid @RequestBody QueryFrameTdPageDTO query) {
        return CommonResponse.success(tdFrameDataService.listPage(query));
    }

    /**
     * 接收北斗数据
     */
    @SatPermission(apiDesc = "接收北斗数据", satellite = true)
    @PostMapping("/receiveBds")
    public CommonResponse<String> receiveBds(@RequestBody @Valid ReceiveBdsFrameDTO receiveBdsFrameDTO) {
        TelemetryParseConfig parseConfig = new TelemetryParseConfig(
                IdUtil.getSnowflakeNextId(),
                DateUtil.toTimestamp(LocalDateTime.now()),
                TelemetryParseConfig.DataTypeEnum.REALTIME);
        TelemetryFrameDataMessage tcpData = new TelemetryFrameDataMessage(receiveBdsFrameDTO.getSatelliteId(),
                HexUtil.hexToBytes(receiveBdsFrameDTO.getBdsData()),  parseConfig);
        try {
            tcpData.setBds(Boolean.TRUE);
            rocketMQService.syncSendOrderly(SatRocketMQGlobalConstant.TOPIC_TELEMETRY_FRAME_DATA_MSG
                    .concat(tcpData.getSatelliteId().toString()), tcpData);
        } catch (Exception e) {
            log.error("遥测帧解析异常", e);
        }
        return CommonResponse.success();
    }



    @SatPermission(apiDesc = "更新微厘推送渠道", satellite = true)
    @PostMapping("/updateAlnesPushChannel")
    public CommonResponse<?> updateAlnesPushChannel(@RequestBody @Valid UpdateAlnesPushChannel updateAlnesPushChannel) {
        if(!Objects.requireNonNull(JacksonUtil.jsonToList(basicFeignService.customDictGet(SatCustomDictGlobalConstant.ALNES_PUSH_CHANNEL_USER).getInfo(), Long.class))
                .contains(SpaceFusionStpUtil.getLoginId())){
            return CommonResponse.error("无权限更新！");
        }
        boolean updateSuccess= satelliteService.lambdaUpdate().set(BSatellite::getPushChannel,updateAlnesPushChannel.getPushChannel())
                .in(BSatellite::getId,updateAlnesPushChannel.getSatelliteIds())
                .update();
        if(!updateSuccess){
            return CommonResponse.error("更新推送渠道失败！");
        }
        log.info("{} 切换卫星 推送渠道[{}] ==>> [{}]", SpaceFusionStpUtil.getLoginInfo().getUsername(),updateAlnesPushChannel.getSatelliteIds().stream().map(satelliteId->{
            BSatellite satellite = CacheManager.getBSatellite(satelliteId);
            satellite.setPushChannel(updateAlnesPushChannel.getPushChannel());
            return CacheManager.getBSatelliteCnName(satelliteId);
        }).toList(),updateAlnesPushChannel.getPushChannel());
        return CommonResponse.success();
    }

    @SatPermission(apiDesc = "获取微厘推送渠道", satellite = true)
    @PostMapping("/getAlnesPushChannel")
    public CommonResponse<ShowAlnesPushChannel> getAlnesPushChannel(@RequestBody @Valid UpdateAlnesPushChannel updateAlnesPushChannel) {
        List<String> pushChannelList = new ArrayList<>(updateAlnesPushChannel.getSatelliteIds().stream().map(satelliteId -> CacheManager.getBSatellite(satelliteId).getPushChannel()).toList());
        pushChannelList.removeIf(StrUtil::isBlank);
        if(CollectionUtil.isEmpty(pushChannelList)){
            pushChannelList.add(StrUtil.EMPTY);
        }
        return CommonResponse.success(new ShowAlnesPushChannel(
                Objects.requireNonNull(JacksonUtil.jsonToList(basicFeignService.customDictGet(SatCustomDictGlobalConstant.ALNES_PUSH_CHANNEL_USER).getInfo(), Long.class)).contains(SpaceFusionStpUtil.getLoginId())
                , pushChannelList.getFirst()));
    }


    /**
     * 通过远程文件回放遥测帧数据
     *
     * @param file            文件流
     * @return
     */
    @SatPermission(apiDesc = "通过远程文件回放遥测帧数据", satellite = true)
    @PostMapping("/datDecryptedData")
    public CommonResponse<?> datDecryptedData(@RequestParam MultipartFile file, HttpServletResponse response) {
        CommonResponse<FrameExtract> extractRet = extractFileData(file);
        if (!extractRet.isStatus()) {
            return extractRet;
        }
        FrameExtract frameExtract = extractRet.getInfo();
        BSatellite satellite = frameExtract.getSatellite();
        List<String> telemetryFrameList = new ArrayList<>();
        Pattern pattern;
        /* 如果属于常规帧，则使用正则表达式匹配帧数据 */
        if (BSatellite.FrameTypeEnum.REGULAR.equals(satellite.getFrameType())) {
            pattern = Pattern.compile(satellite.getRegularFrameParseConfig().getFrameRegex());
        } else {
            pattern = CacheManager.getAlnesPkgPattern(satellite.getId());
        }
        Matcher matcher = pattern.matcher(frameExtract.getHexData());
        while (matcher.find()) {
            telemetryFrameList.add(matcher.group());
        }
        byte[] sateCode = HexUtil.hexToBytes(satellite.getSignCode()),
        firstPackageHeader = HexUtil.hexToBytes("1ACFFC1D");
        TelemetryParseConfig parseConfig = TelemetryParseConfig.builder()
                .telemetryPlanId(IdUtil.getSnowflakeNextId())
                .frameInsertTime(Timestamp.valueOf(LocalDateTime.now()))
                .skipDelayedPackage(false)
                .parseParam(Boolean.FALSE)
                .parseCustomizedParam(false)
                .sendToHealthCheckQueue(false)
                .pushByWebsocket(false)
                .dataTypeEnum(TelemetryParseConfig.DataTypeEnum.REALTIME)
                .build();

        if(CollectionUtil.isNotEmpty(telemetryFrameList)){
            StringBuilder frameBuilder = new StringBuilder();
            AtomicInteger frameCount = new AtomicInteger();
            telemetryFrameList.forEach(data->{
                TelemetryFrameDataMessage tcpData = new TelemetryFrameDataMessage(satellite.getId(), HexUtil.hexToBytes(data), parseConfig);
                RegularTelemetryFrame frameHandler = (RegularTelemetryFrame)TelemetryFrameFactory.makeTelemetryFrame(tcpData);
                try {
                    FrameUnpackResult frameUnpackResult = frameHandler.unpack();
                    frameBuilder.append(ByteUtil.toHex(firstPackageHeader));
                    frameBuilder.append(ByteUtil.toHex(sateCode));
                    frameBuilder.append(ByteUtil.toHex( frameHandler.getFixedPackageData()));
                    frameBuilder.append(ByteUtil.toHex(frameHandler.getCount()));
                    frameBuilder.append(ByteUtil.toHex(frameHandler.getFirstPackageHeaderPointer()));
                    frameBuilder.append(ByteUtil.toHex(frameHandler.getDecryptedData()));
                    frameBuilder.append(ByteUtil.toHex(frameHandler.getChecksum()));
                    frameCount.incrementAndGet();
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
            log.info("{}#提取到遥测帧#{}", frameExtract.getSatellite().getCnName(), frameCount.get());
            String tempName = frameExtract.getSatellite().getEnName() + "_" + UUID.randomUUID() + ".dat";
            writeFile(response, tempName, frameBuilder);
        }

        return CommonResponse.success();
    }

    public static void main(String[] args) {
        // 提取每个文件以1ACFFC1DDD43 开头，总长度为1024的字符串，最后16进制转byte ,统一转入一个dat里面
        /* 遥测帧同步头(帧同步码+卫星识别码) */
        String frameHeaderHex = "1ACFFC1DDD43";
        /* 遥测帧固定长度(bytes) */
        int frameByteLen = 1024;
        /* 遥测帧固定长度(hex字符) */
        int frameHexLen = frameByteLen * 2;
        /* 遥测帧正则，以同步头开头、总长度为1024字节的十六进制串 */
        Pattern framePattern = Pattern.compile(String.format("(?i)%s[0-9a-f]{%d}", frameHeaderHex, frameHexLen - frameHeaderHex.length()));
        /* 行首时标正则，格式：2026/10/11    10:31:09.188 */
        Pattern timeFlagPattern = Pattern.compile("^\\d{4}/\\d{1,2}/\\d{1,2}\\s+\\d{1,2}:\\d{2}:\\d{2}(?:\\.\\d{1,3})?\\s*");
        /* 主路径，命令行第一个参数可指定 */
        String rootPath =  "C:\\Users\\wh\\Documents\\zy03\\1";
        /* 文件名列表，命令行第二个及之后的参数可指定，默认取主路径下所有txt文件 */
        List<String> files = FileUtil.loopFiles(new File(rootPath), path -> "txt".equals(FileUtil.getSuffix(path)))
                .stream().map(File::getName).toList();
        if (StrUtil.isEmpty(rootPath) || CollectionUtil.isEmpty(files)) {
            System.out.println("请指定待提取的txt文件路径或文件名！");
            return;
        }

        /* 所有文件按行去除时标后拼接为统一的内容 */
        StringBuilder allFrameData = new StringBuilder();
        for (String fileName : files) {
            File file = new File(rootPath, fileName);
            if (!FileUtil.exist(file)) {
                System.out.println(String.format("文件不存在，已跳过：%s", fileName));
                continue;
            }
            /* 每次读取一个文件并按行读取，清除每行时标后放入统一的内容 */
            AtomicInteger lineCount = new AtomicInteger();
            try (BufferedReader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
                String line;
                while (ObjectUtil.isNotNull(line = reader.readLine())) {
                    allFrameData.append(timeFlagPattern.matcher(line).replaceFirst(""));
                    lineCount.incrementAndGet();
                }
            } catch (IOException e) {
                throw new InvalidParamException(e.getMessage());
            }
            System.out.println(String.format("%s 读取 %s 行", fileName, lineCount.get()));
        }

        /* 在统一的内容中匹配遥测帧，16进制转byte后写入同一个dat文件 */
        String mergeFilePath = FileUtil.normalize(rootPath + File.separator + "planFrameData_驭星_中兴2.4米_中移03星_2026年10月11日11时36分27秒_"+ RandomUtil.randomNumbers(3)+".dat");
        AtomicInteger frameCount = new AtomicInteger();
        try (FileOutputStream out = new FileOutputStream(mergeFilePath)) {
            Matcher matcher = framePattern.matcher(allFrameData);
            while (matcher.find()) {
                out.write(HexUtil.hexToBytes(matcher.group()));
                frameCount.incrementAndGet();
            }
        } catch (IOException e) {
            throw new InvalidParamException(e.getMessage());
        }
        System.out.println(String.format("共提取遥测帧 %s 帧，已合并至文件：%s", frameCount.get(), mergeFilePath));
    }


}
