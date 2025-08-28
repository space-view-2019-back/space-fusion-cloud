package com.ht.cloud.lifecycle;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.constant.RedisGlobalConstant;
import com.ht.cloud.model.bo.InstructionQueueMessage;
import com.ht.cloud.sender.InstructionUploadThread;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * @program: sat_manager
 * @description:
 * @author: JiachengLai
 * @create: 2020-07-03
 **/

@Slf4j
@Component
public class RunAtStart implements ApplicationRunner {

    @Autowired
    private IRedisService redisService;

    @Override
    public void run(ApplicationArguments args) {
        Map<Object, Object> redisObjMap = redisService.hGetAll(RedisGlobalConstant.HASH_SMC_INSTRUCTION_SEND_QUEUE);
        if (CollectionUtil.isNotEmpty(redisObjMap)) {
            redisObjMap.forEach((key, val) -> {
                VirtualThreadExecutorSingleton.getInstance().execute(new InstructionUploadThread(JacksonUtil.parseObject(val.toString(), InstructionQueueMessage.class)));
            });
        }

    }

}



