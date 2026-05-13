package com.ht.cloud.utils.emposat;

import com.dtflys.forest.Forest;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ht.cloud.model.dto.emposat.OrbitKeplerDTO;
import com.ht.cloud.model.dto.emposat.OrbitTleDTO;
import com.ht.cloud.model.dto.emposat.TaskCancelDTO;
import com.ht.cloud.model.dto.emposat.TaskModifyDTO;
import com.ht.cloud.model.dto.emposat.TrackApplyDTO;
import com.ht.cloud.model.vo.emposat.OrbitResultVO;
import com.ht.cloud.model.vo.emposat.TaskResultVO;
import com.ht.cloud.service.IDCustomDictService;
import com.sf.core.utils.JacksonUtil;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

/**
 * Emposat外部接口调用客户端
 * 项目启动时从 d_custom_dict 表 EMPOSAT_REQUEST key读取配置并初始化单例
 * 外部调用通过 EmposatClient.getInstance().xxx()
 */
@Slf4j
public class EmposatClient {

    /** 字典label: Emposat配置 */
    public static final String LABEL_EMPOSAT_CONFIG = "EMPOSAT_REQUEST";

    /**
     * Emposat配置对象
     */
    @Data
    public static class EmposatConfig {
        private String url;
        private String token;
    }

    /**
     * 单例实例，由项目启动时初始化
     */
    private static volatile EmposatClient instance;

    private final String baseUrl;
    private final String token;

    private EmposatClient(String baseUrl, String token) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
        this.token = token;
    }

    /**
     * 获取单例实例
     */
    public static EmposatClient getInstance() {
        if (instance == null) {
            throw new IllegalStateException("EmposatClient未初始化，请检查数据库 d_custom_dict 表中是否配置了 " + LABEL_EMPOSAT_CONFIG);
        }
        return instance;
    }

    /**
     * 项目启动时调用此方法完成实例初始化
     * 从 d_custom_dict 表中 key=EMPOSAT_REQUEST 的value读取JSON: {"url":"...","token":"..."}
     */
    public static void init(IDCustomDictService dictService) {
        try {
            String configJson = dictService.getValue(LABEL_EMPOSAT_CONFIG);
            if (configJson == null) {
                log.warn("EmposatClient 未配置（key=EMPOSAT_REQUEST），跳过初始化");
                return;
            }
            EmposatConfig config = JacksonUtil.parseObject(configJson, EmposatConfig.class);
            if (config.getUrl() == null || config.getToken() == null) {
                log.warn("EmposatClient 配置不完整（缺少url或token），跳过初始化");
                return;
            }
            instance = new EmposatClient(config.getUrl(), config.getToken());
            log.info("EmposatClient 初始化成功, baseUrl: {}", config.getUrl());
        } catch (Exception e) {
            log.warn("EmposatClient 初始化失败，请检查 d_custom_dict 表中 EMPOSAT_REQUEST 配置", e);
        }
    }

    // ==================== 卫星任务申请 ====================

    /**
     * 卫星任务申请
     * POST /traceplan/external/traceplan/trackApplication
     *
     * @param dto 任务申请参数
     * @return 申请结果
     */
    public TaskResultVO trackApplication(TrackApplyDTO dto) {
        log.info("Emposat 卫星任务申请: {}", dto);
        return Forest.post(baseUrl + "traceplan/external/traceplan/trackApplication")
                .addHeader("token", token)
                .addBody(dto)
                .execute(TaskResultVO.class);
    }

    // ==================== 卫星任务修改 ====================

    /**
     * 卫星任务修改
     * POST /traceplan/external/traceplan/changeTaskInfo
     *
     * @param dtoList 任务修改参数列表
     * @return 修改结果
     */
    public TaskResultVO changeTaskInfo(java.util.List<TaskModifyDTO> dtoList) {
        log.info("Emposat 卫星任务修改: {}", dtoList);
        return Forest.post(baseUrl + "traceplan/external/traceplan/changeTaskInfo")
                .addHeader("token", token)
                .addBody(dtoList)
                .execute(TaskResultVO.class);
    }

    // ==================== 卫星任务取消 ====================

    /**
     * 卫星任务取消
     * POST /traceplan/external/traceplan/cancelTracking
     *
     * @param dto 任务取消参数
     * @return 取消结果
     */
    public TaskResultVO cancelTracking(TaskCancelDTO dto) {
        log.info("Emposat 卫星任务取消: {}", dto);
        return Forest.post(baseUrl + "traceplan/external/traceplan/cancelTracking")
                .addHeader("token", token)
                .addBody(dto)
                .execute(TaskResultVO.class);
    }

    // ==================== 外部推送轨道瞬根 ====================

    /**
     * 外部推送轨道瞬根
     * PUT /orbit/orbit/kepler
     *
     * @param dto 轨道瞬根参数
     * @return 推送结果
     */
    public OrbitResultVO pushOrbitKepler(OrbitKeplerDTO dto) {
        log.info("Emposat 推送轨道瞬根: {}", dto);
        return Forest.put(baseUrl + "orbit/orbit/kepler")
                .addHeader("token", token)
                .addBody(dto)
                .execute(OrbitResultVO.class);
    }

    // ==================== 外部推送轨道TLE ====================

    /**
     * 外部推送轨道TLE
     * PUT /orbit/orbit/tle
     *
     * @param dto 轨道TLE参数
     * @return 推送结果
     */
    public OrbitResultVO pushOrbitTle(OrbitTleDTO dto) {
        log.info("Emposat 推送轨道TLE: {}", dto);
        return Forest.put(baseUrl + "orbit/orbit/tle")
                .addHeader("token", token)
                .addBody(dto)
                .execute(OrbitResultVO.class);
    }
}
