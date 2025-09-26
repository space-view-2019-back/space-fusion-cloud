package com.sf.suite.util;

import cn.hutool.core.util.ObjectUtil;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.service.IRedisService;
import com.sf.suite.constant.SfSuiteCustomDictLabelConstant;
import com.sf.suite.model.entity.BFmComputer;
import com.sf.suite.model.entity.RFmComputerUser;
import com.sf.suite.service.*;
import com.sf.suite.thread.EventPullThread;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Getter
@Component
public class ServiceUtil {

    /* 用于调用 @Autowired注入的参数 */
    public static ServiceUtil instance;


    @Autowired
    private IRedisService redisService;

    @Autowired
    private IBFmComputerService fmComputerService;

    @Autowired
    private IDCustomDictService customDictService;

    @Autowired
    private IRFmComputerUserService fmComputerUserService;

    @Autowired
    private ISFmEventHandleQueueService fmEventHandleQueueService;

    @Autowired
    private ISFmHandleFileLogsService fmHandleFileLogsService;

    private final ConcurrentHashMap<String, BFmComputer> computerHashMap = new ConcurrentHashMap<>();

    private final ConcurrentHashMap<String, RFmComputerUser> computerUserHashMap = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        instance = this;
        initService();
        loadTask();
    }

    private void loadTask() {
        VirtualThreadExecutorSingleton.getInstance().execute(new EventPullThread(Integer.valueOf(customDictService.getValue(SfSuiteCustomDictLabelConstant.EVENT_PULL_SIZE_CFG))));
    }

    private void initService() {
        Map<Long ,String> computerMap = new ConcurrentHashMap<>();
        fmComputerService.list().forEach(computer -> {
            computerHashMap.put(computer.getHostName(), computer);
            computerMap.put(computer.getId(), computer.getHostName());
        });
        fmComputerUserService.list().forEach(computer -> {
            computerUserHashMap.put(computerUserKey(computerMap.get(computer.getComputerId()),computer.getUserName()),computer);
        });
    }

    public static String computerUserKey(String hostName,String userName){
        return String.format("%s:%s",hostName,userName);
    }

    public BFmComputer addComputer (String hostName) {
        // 第一次检查，如果已存在则直接返回
        BFmComputer fmComputer = computerHashMap.get(hostName);
        if (ObjectUtil.isNotNull(fmComputer)) {
            return fmComputer;
        }
        // 为每个hostName动态创建一个锁对象
         fmComputer = computerHashMap.computeIfAbsent(hostName, k -> BFmComputer.make(hostName));
        synchronized (fmComputer) {
            try {
                fmComputerService.save(fmComputer);
                log.info("设备编码[{}] 已成功入库",hostName);
            } catch (DuplicateKeyException e) {
                log.error("设备编码 [{}] 并发插入失败，数据已存在。从数据库中获取...", hostName);
               return computerHashMap.get(hostName);
            }
        }
        return fmComputer;
    }

    public RFmComputerUser addComputerUser (BFmComputer fmComputer,String userName) {
        // 第一次检查，如果已存在则直接返回
        String computerUserKey = computerUserKey(fmComputer.getHostName(),userName);
        RFmComputerUser fmComputerUser = computerUserHashMap.get(computerUserKey);
        if (ObjectUtil.isNotNull(fmComputerUser)) {
            return fmComputerUser;
        }
        // 为每个hostName动态创建一个锁对象
        fmComputerUser = computerUserHashMap.computeIfAbsent(computerUserKey, k -> RFmComputerUser.make(fmComputer.getId(), userName));
        synchronized (fmComputerUser) {
            try {
                fmComputerUserService.save(fmComputerUser);
                log.info("设备用户 [{}]已成功入库",computerUserKey);
            } catch (DuplicateKeyException e) {
                log.error("设备用户 [{}] 并发插入失败，数据已存在。从数据库中获取...", computerUserKey);
                return computerUserHashMap.get(computerUserKey);
            }
        }
        return fmComputerUser;
    }

}
