package com.ht.cloud.sender;

import com.sf.core.exception.InvalidParamException;
import org.apache.commons.lang3.ObjectUtils;

import java.util.HashMap;
import java.util.Map;


public class InstructionSendCenter {

    /**
     * key-telemetryPlanId value-指令发送线程的Map
     * <p>
     * 用于存储遥测计划ID（telemetryPlanId）与对应的指令上传线程（InstructionUploadThread）的映射关系。
     * 通过遥测计划ID可以快速获取对应的上传线程。
     */
    public static Map<Long, InstructionUploadThread> satIdSendThreadMap = new HashMap<>();


    /**
     * 获取与指定遥测计划ID对应的上传线程。
     * <p>
     * 该方法首先从 satIdSendThreadMap 中根据遥测计划ID（telemetryPlanId）查找线程。
     * 如果找到了对应的线程对象，则直接返回该线程。
     * 如果没有找到，则抛出 InvalidParamException 异常，提示队列异常。
     *
     * @param telemetryPlanId 遥测计划ID
     * @return 返回与遥测计划ID对应的 InstructionUploadThread 线程
     * @throws InvalidParamException 如果未找到对应的上传线程，则抛出该异常
     */
    public static InstructionUploadThread getUploadThread(Long telemetryPlanId) {
        // 从线程映射表中获取指定遥测计划ID对应的上传线程
        InstructionUploadThread thread = satIdSendThreadMap.get(telemetryPlanId);

        // 如果找到了线程对象，直接返回
        if (ObjectUtils.isNotEmpty(thread)) {
            thread.printInfo();
            return thread;
        }

        // 如果没有找到线程对象，抛出队列异常
        throw new InvalidParamException("队列异常!!!");
    }

}
