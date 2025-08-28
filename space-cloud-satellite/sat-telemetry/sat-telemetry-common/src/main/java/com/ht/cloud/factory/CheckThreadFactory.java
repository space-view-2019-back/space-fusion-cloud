package com.ht.cloud.factory;

import cn.hutool.core.lang.Dict;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.extra.expression.ExpressionUtil;
import com.ht.cloud.constant.RedisGlobalConstant;
import com.ht.cloud.model.bo.CheckSubscribe;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.service.IDEnumerateService;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.RegexUtil;
import com.sf.core.utils.SpringUtil;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @program: sat-manager-cloud
 * @description: 规则判读线程工厂
 * @author: JiachengLai
 * @create: 2022-05-20
 **/

@Slf4j
public class CheckThreadFactory {

    /* key-subscribeId value-线程 */
    public static Map<Long, Thread> subscribeIdThreadMap = new ConcurrentHashMap<>();

    /* key-subscribeId value-Lock对象 */
    public static Map<Long, Object> subscribeIdLockMap = new ConcurrentHashMap<>();

    static {
        /* 用于Redis正常，项目重启时恢复 订阅数据及订阅线程 */
        Map<Object, Object> subscribeIdSubscribeJsonMap = SpringUtil.getBean(IRedisService.class).hGetAll(RedisGlobalConstant.HASH_SMC_HEALTHMONITOR_CHECKSUBSCRIBE_SUBSCRIBEID);
        subscribeIdSubscribeJsonMap.forEach((key, value) -> {
            CheckSubscribe subscribe = getCheckSubscribe(Long.valueOf(key.toString()));
            if (ObjectUtil.isNotNull(subscribe)) {
                log.info("检测到服务重启，已从Redis中恢复规则订阅“{}”", subscribe.getDescription());
                makeCheckThread(subscribe);
            }
        });
    }

    /**
     * 创建订阅规则判读线程
     */
    public static void makeCheckThread(CheckSubscribe subscribe) {
        Long subscribeId = subscribe.getId();
        String exp = subscribe.getExp();
        String description = subscribe.getDescription();
        List<String> paramIds = RegexUtil.getSnowflakeIds(exp);
        SpringUtil.getBean(IRedisService.class).hSet(RedisGlobalConstant.HASH_SMC_HEALTHMONITOR_CHECKSUBSCRIBE_SUBSCRIBEID, subscribeId.toString(), JacksonUtil.toJsonString(subscribe));

        /* 创建lock */
        Object lock = new Object();
        subscribeIdLockMap.put(subscribeId, lock);

        Thread checkThread = new Thread(() -> {
            log.info("规则判读线程“{}”，初始化成功...", description);

            synchronized (lock) {
                while (true) {
                    try {
                        lock.wait();
                    } catch (InterruptedException e) {
                        log.info("规则判读线程“{}”，已中止！", description);
                        break;
                    }

                    log.info("规则判读线程“{}”，唤醒成功！", description);
                    boolean isReady = true;
                    String calcExp = exp;
                    for (String paramId : paramIds) {
                        Object paramDataObj = SpringUtil.getBean(IRedisService.class).hGet(RedisGlobalConstant.HASH_SMC_HEALTHMONITOR_PARAMDATA_PARAMID, paramId);
                        if (ObjectUtil.isNull(paramDataObj)) {
                            log.info("判读规则“{}”跳过判读，原因:参数{}无历史值...", description, paramId);
                            isReady = false;
                            break;
                        }
                        Double paramValue = JacksonUtil.parseObject(paramDataObj.toString(), BParamData.class).getParamValue();

                        calcExp = calcExp.replaceAll(paramId, paramValue.toString());
                    }

                    if (isReady) {
                        boolean eval = Boolean.parseBoolean(ExpressionUtil.eval(calcExp, Dict.create()).toString());
                        if (eval == subscribe.getExpectedResult()) {
                            log.info("规则判读线程“{}”，判读成功！已调用回调函数！", description);
                            try {
                                CheckThreadFactory.onCheckSuccess(subscribe);
                            } catch (Exception e) {
                                log.error(String.format("规则判读线程“%s”，回调函数调用失败！", description), e);
                            }
                        } else {
                            log.info("规则判读线程“{}”，判读失败！", description);
                        }
                    } else {
                        log.info("规则判读线程“{}”，参数缓存未就绪，跳过判读...", description);
                    }
                }
            }
        });
        checkThread.start();
        subscribeIdThreadMap.put(subscribeId, checkThread);
    }

    /**
     * 触发订阅规则判读线程
     */
    public static void triggerCheckThread(Long subscribeId) {
        CheckSubscribe subscribe = getCheckSubscribe(subscribeId);
        /* 启动判读线程 */
        Object lock = subscribeIdLockMap.get(subscribeId);
        synchronized (lock) {
            log.info("规则判读线程“{}”，触发唤醒！", subscribe.getDescription());
            lock.notify();
        }
    }

    /**
     * 销毁订阅规则判读线程
     */
    public static void destroyCheckThread(Long subscribeId) {
        CheckSubscribe subscribe = getCheckSubscribe(subscribeId);
        if (ObjectUtil.isNull(subscribe)) {
            return;
        }
        /* 中止判读线程 */
        Thread checkThread = subscribeIdThreadMap.get(subscribeId);
        checkThread.interrupt();
        /* 移除这个线程记录 */
        subscribeIdThreadMap.remove(subscribeId);
        /* 删除锁 */
        subscribeIdLockMap.remove(subscribeId);
        /* 从Redis中移除订阅规则记录 */
        SpringUtil.getBean(IRedisService.class).hDel(RedisGlobalConstant.HASH_SMC_HEALTHMONITOR_CHECKSUBSCRIBE_SUBSCRIBEID, subscribeId.toString());

        /* 打印日志 */
        log.info("规则判读线程“{}”，判读中止，订阅已取消！", subscribe.getDescription());
    }

    /**
     * 触发判读成功的回调函数
     */
    public static void onCheckSuccess(CheckSubscribe subscribe) throws Exception {
        log.info("规则判读线程“{}”，判读成功，触发callback！", subscribe.getDescription());
        String backendUrl = SpringUtil.getBean(IDEnumerateService.class).getByLabel("BACKEND_URL").getValue() + subscribe.getCallbackUrl();
        String callbackParam = subscribe.getCallbackParam();
        Object response = null;

//        switch (subscribe.getCallbackType()) {
//            case FORM:
//                response = HttpUtil.requestByGateway(HttpUtil.RequestType.POST_FORM, backendUrl, callbackParam, null);
//                break;
//            case JSON:
//                response = HttpUtil.requestByGateway(HttpUtil.RequestType.POST_JSON, backendUrl, callbackParam, null);
//                break;
//            default:
//                // do nothing
//        }
        log.info("规则判读线程“{}”，callback触发成功！返回内容:{}", subscribe.getDescription(), JacksonUtil.toJsonString(response));
    }

    /**
     * 获取CheckSubscribe对象
     */
    public static CheckSubscribe getCheckSubscribe(Long subscribeId) {
        Object subscribeObj = SpringUtil.getBean(IRedisService.class).hGet(RedisGlobalConstant.HASH_SMC_HEALTHMONITOR_CHECKSUBSCRIBE_SUBSCRIBEID, subscribeId.toString());

        if (ObjectUtil.isNull(subscribeObj)) {
            return null;
        }

        return JacksonUtil.parseObject(subscribeObj.toString(), CheckSubscribe.class);
    }

    /**
     * 建立参数与判读订阅之间的联系
     */
    public static void buildParamSubscribeConnection(CheckSubscribe checkSubscribe) {
        Long subscribeId = checkSubscribe.getId();

        /* 获取表达式中的所有参数id */
        List<String> paramIds = RegexUtil.getSnowflakeIds(checkSubscribe.getExp());

        /* 建立参数与判读订阅的关联 */
        paramIds.forEach(paramId -> {
            SpringUtil.getBean(IRedisService.class).sAdd(String.format(RedisGlobalConstant.SET_SMC_HEALTHMONITOR_CHECKPARAM_SUBSCRIBEID, paramId), subscribeId.toString());
        });
    }

    /**
     * 销毁参数与判读订阅之间的联系
     */
    public static void destroyParamSubscribeConnection(CheckSubscribe checkSubscribe) {
        /* 获取表达式中的所有参数id */
        List<String> paramIds = RegexUtil.getSnowflakeIds(checkSubscribe.getExp());

        /* 解除参数与判读订阅的关联 */
        paramIds.forEach(paramId -> cancelParamSubscribeConnection(paramId, checkSubscribe.getId().toString()));
    }

    /**
     * 取消参数与判读订阅之间的联系
     */
    public static void cancelParamSubscribeConnection(String paramId, String subscribeId) {
        SpringUtil.getBean(IRedisService.class).sRemove(String.format(RedisGlobalConstant.SET_SMC_HEALTHMONITOR_CHECKPARAM_SUBSCRIBEID, paramId), subscribeId);
    }
}
