package com.ht.cloud.startup;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.constant.RedisGlobalConstant;
import com.ht.cloud.model.bo.ParseDatConfig;
import com.ht.cloud.model.entity.BPackageData;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.thread.DataTransPackageThread;
import com.ht.cloud.thread.EfParamPushThread;
import com.ht.cloud.thread.HyParamPushThread;
import com.ht.cloud.thread.TempFrameDataSyncThread;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.logging.log4j.core.config.Order;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * @program: sat-manager-cloud-dev
 * @description: 参数推送管理类，封装了参数推送的逻辑，提供统一的管理和执行入口
 * @author: JiachengLai
 * @create: 2024-12-12
 **/
@Slf4j
@Order(999)
@Component
@ConditionalOnProperty(name = "startup.ParamDataPusher.enabled", havingValue = "true", matchIfMissing = true)
public class ParamDataPusher implements CommandLineRunner {

    @Autowired
    private IRedisService redisService;

    /**
     * 寰宇推送线程缓存
     */
    private static HyParamPushThread hyParamPushThread;

    /**
     * 8511推送线程缓存
     */
    private static EfParamPushThread efParamPushThread;

    /**
     * 支持推送的遥测类型集合
     */
    private static final Set<TelemetryTypeEnum> pushTelemetryTypeSet = new HashSet<>(Arrays.asList(
            TelemetryTypeEnum.DELAYED,
            TelemetryTypeEnum.REALTIME
    ));

    /**
     * 单线程池，用于执行推送任务
     */
    public static final ExecutorService singleThreadPool = Executors.newSingleThreadExecutor();

    @Override
    public void run(String... args) {
        loadDatPackageQueue();
        loadingPushThread();
        log.info("[参数推送]遥测推送线程加载完毕...");
    }

    /**
     * 初始化数传遥测包队列
     * <p>
     * 从 Redis 中加载遥测数传包配置并将其加入到任务线程池中进行异步处理。
     */
    private void loadDatPackageQueue() {
        log.info("========数传遥测包解析队列初始化==========");
        Map<Object, Object> objectMap = redisService.hGetAll(RedisGlobalConstant.HASH_SMS_TELEMETRY_DATA_TRANS_PACKAGE);
        if (CollectionUtil.isNotEmpty(objectMap)) {
            objectMap.values().forEach(objVal -> {
                singleThreadPool.execute(new DataTransPackageThread(JacksonUtil.parseObject(objVal.toString(), ParseDatConfig.class)));
            });
        }
    }

    /**
     * 加载并启动推送线程
     * <p>
     * 初始化 HyParam 和 EfParam 推送线程，并将其加入虚拟线程池以执行。
     */
    private void loadingPushThread() {
//        VirtualThreadExecutorSingleton.getInstance().execute(new TempFrameDataSyncThread());
//        hyParamPushThread = new HyParamPushThread();
//        VirtualThreadExecutorSingleton.getInstance().execute(hyParamPushThread);
//        efParamPushThread = new EfParamPushThread();
//        VirtualThreadExecutorSingleton.getInstance().execute(efParamPushThread);
    }

    /**
     * 推送参数数据
     * <p>
     * 将遥测数据推送到对应的线程进行处理。
     * 仅支持特定的遥测类型，其他类型将记录警告日志。
     *
     * @param packageDataList 参数数据列表，包含待推送的遥测数据包
     */
    public static void pushParamData(List<BPackageData> packageDataList) {
//        if (packageDataList == null || packageDataList.isEmpty()) {
//            log.warn("参数数据列表为空，推送任务取消");
//            return;
//        }
//
//        TelemetryTypeEnum typeEnum = packageDataList.getFirst().getTypeEnum();
//        if (pushTelemetryTypeSet.contains(typeEnum)) {
//            log.info("开始推送参数数据，类型：{}", typeEnum);
//            hyParamPushThread.addData(packageDataList);
//            efParamPushThread.addData(packageDataList);
//        } else {
//            log.warn("不支持的遥测类型：{}，推送任务取消", typeEnum);
//        }
    }
}
