package com.ht.cloud.util;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.ht.cloud.cache.AitDynamicDataSourceCache;
import com.ht.cloud.model.entity.BCodec;
import com.ht.cloud.model.entity.BParaClass;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.vo.instruction.InstructionJudgeLogs;
import com.ht.cloud.model.vo.instruction.InstructionLogs;
import com.ht.cloud.model.vo.redis.AitFrameDataVO;
import com.ht.cloud.model.vo.redis.AitPackageDataVO;
import com.ht.cloud.service.IBCodecService;
import com.ht.cloud.thread.CommandQueueThread;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Getter
@Component
public class ServiceUtil {
    public static Long SERVICE_ID = 999L;

    /* 用于调用 @Autowired注入的参数 */
    public static ServiceUtil instance;

    @Setter
    private AitDynamicDataSourceCache aitDynamicDataSourceCache;

    @Autowired
    private IBCodecService codecService;

    private CommandQueueThread commandQueueThread;

    /*=======================遥测参数相关缓存==================================*/
    /**
     * KEY:PARENT_GUID
     */
    @Setter
    private Map<String, List<BParaClass>> satellitePackageMap = new HashMap<>();
    /**
     * 遥测包和遥测参数的内存缓存
     * KEY: PARA_CLASS_GUID + PARENT_GUID
     */
    @Setter
    private Map<String, List<BParam>> packageParamMap = new HashMap<>();

    /**
     * GUID - SID
     */
    private Map<Long, Long> satCodeMap = new HashMap<>();


    /**
     * KEY:卫星ID
     */
    @Setter
    private ConcurrentHashMap<String, InstructionLogs> satelliteCommandMap = new ConcurrentHashMap<>();


    /**
     * KEY:卫星ID
     */
    @Getter
    private ConcurrentHashMap<Long, AitFrameDataVO> satelliteFrameMap = new ConcurrentHashMap<>();

    @Getter
    private ConcurrentHashMap<Long, BCodec> satelliteFrameCodeMap = new ConcurrentHashMap<>();


    @Getter
    private ConcurrentHashMap<String, AitPackageDataVO> satellitePackageDataMap = new ConcurrentHashMap<>();

    /**
     * 指令日志缓存
     * KEY: starCode (卫星编码)
     * VALUE: List<InstructionLogs> (每个starCode最多缓存最新的20条)
     */
    private static final int MAX_INSTRUCTION_LOG_SIZE = 20;

    private ConcurrentHashMap<String, List<InstructionLogs>> instructionLogsCache = new ConcurrentHashMap<>();


    @PostConstruct
    public void init() {
        instance = this;
        startCommandQueue();
    }

    private void startCommandQueue() {
        commandQueueThread = new CommandQueueThread();
        VirtualThreadExecutorSingleton.getInstance().execute(commandQueueThread);
    }

    public void aitDynamicDataSourceCache(AitDynamicDataSourceCache aitDynamicDataSourceCache) {
        setAitDynamicDataSourceCache(aitDynamicDataSourceCache);
    }

    public String getParamKey(Long satId, Long paramId) {
        return String.format("%s_%s", satId, paramId);
    }

    public String getParamKey(Long satId, String paramId) {
        return String.format("%s_%s", satId, paramId);
    }

    public String time(String time) {
        return time.substring(0, 19);
    }

    public void putCommand(InstructionLogs command) {
        if (ObjectUtil.isNull(command)) {
            return;
        }
        InstructionLogs pushLog =   satelliteCommandMap.compute(command.getStarCode(), (k, oldVal) -> {
            // 1) 缓存没有：直接放入
            if (oldVal == null) {
                return command;
            }
            // 2) waterId 不同：视为新指令，整体替换
            if (!Objects.equals(command.getWaterId(), oldVal.getWaterId())) {
                return command;
            }
            if(oldVal.isError()){
                command.setJudgeLogs(oldVal.getJudgeLogs());
                return command;
            }
            if (StrUtil.isBlank(command.getUserName())) {
                oldVal.copyAck(command);
            } else {
                oldVal.copyBasic(command);
            }
            return oldVal; // 保持旧引用，已被合并更新
        });
        pushLog.pushMsg();
    }

    public InstructionLogs getCommand(String starCode) {
        return satelliteCommandMap.get(starCode);
    }

    public void putCommand(InstructionJudgeLogs instructionLogs) {
        satelliteCommandMap.putIfAbsent(instructionLogs.getStarCode(), new InstructionLogs(instructionLogs));
        satelliteCommandMap.get(instructionLogs.getStarCode()) .addLogs(instructionLogs);
    }


    /**
     * 添加指令日志到缓存
     * 每个starCode最多保留最新的20条记录
     * 新日志追加到末尾，超过限制时删除第一个（最旧的）
     *
     * @param log 指令日志
     */
    public void addInstructionLog(InstructionLogs log) {
        if (log == null || log.getStarCode() == null) {
            return;
        }
        instructionLogsCache.compute(log.getStarCode(), (key, logsList) -> {
            if (logsList == null) {
                logsList = new ArrayList<>();
            }
            // 追加新日志到末尾
            logsList.add(log);
            // 如果超过限制，删除第一个（最旧的）
            if (logsList.size() > MAX_INSTRUCTION_LOG_SIZE) {
                logsList.removeFirst();
            }
            return logsList;
        });
    }


    /**
     * 获取指定starCode的指令日志列表（最多20条）
     *
     * @param starCode 卫星编码
     * @return 指令日志列表，如果不存在则返回空列表
     */
    public List<InstructionLogs> getInstructionLogs(Long starCode) {
        return instructionLogsCache.get(starCode);
    }


    public static void main(String[] args) {
//        AitCommandVO cacheVo = new AitCommandVO(), command = new AitCommandVO();
//
//        cacheVo.setWaterId("111");
//        command.setWaterId("111");
//
//        cacheVo.setStarCode(111L);
//        command.setStarCode(111L);
//        cacheVo.setCackDesc("111111");
//        command.setCommandName("test");
//
//        ServiceUtil util = new ServiceUtil();
//
//        System.out.println(JacksonUtil.toJsonString(util.putCommand(command)));
//        System.out.println(JacksonUtil.toJsonString(util.putCommand(cacheVo)));
    }

}
