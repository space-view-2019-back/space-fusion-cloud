package com.ht.cloud.config;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.enums.TransCodingStatusEnum;
import com.ht.cloud.model.dto.meeting.AIMeetingAudioDTO;
import com.ht.cloud.model.dto.meeting.stream.AudioStreamNotifyDTO;
import com.ht.cloud.model.entity.RCourseContent;
import com.ht.cloud.service.IRCourseContentService;
import com.ht.cloud.socket.AudioWebSocket;
import com.sf.core.constant.SfCoreRedisGlobalConstant;
import com.sf.core.model.dto.file.FileTransDTO;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.FileUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Slf4j
@Component
public class RedisFileTransMessageReceiver {

    @Autowired
    private IRedisService redisService;

    @Autowired
    private IRCourseContentService courseContentService;

    public void receiveMessage(String handleKey, String channel) {
        handleKey = handleKey.replaceAll("\"","");
        log.info("文件转换结果 {}",handleKey);
            Object redObj =  redisService.hGet(SfCoreRedisGlobalConstant.HASH_SMC_SF_CORE_LIBRE_OFFICE_TRANS,handleKey);
        log.info("=========文件换成信息====== \n {} ===============",redObj);
            if(ObjectUtil.isNotNull(redObj)){
                FileTransDTO fileTransDTO =  JacksonUtil.parseObject(redObj.toString(), FileTransDTO.class);
                if(ObjectUtil.isNotNull(fileTransDTO)){
                    Long dataId = Long.valueOf(handleKey);
                    File outFIle = new File(fileTransDTO.getOutFile());
                    List<String> storagePaths = new ArrayList<>();
                    if(!outFIle.isDirectory()){
                        log.info("=====单文件======");
                        storagePaths.add(outFIle.getName());
                    }else{
                        log.info("====文件夹====");
                        String rootPath = outFIle.getName()+File.separator;
                        for(File file : Objects.requireNonNull(outFIle.listFiles())){
                            storagePaths.add(rootPath+file.getName());
                        }
                    }
                    courseContentService.lambdaUpdate().eq(RCourseContent::getId, dataId)
                            .set(RCourseContent::getTransCodingStatus, TransCodingStatusEnum.SUCCESS)
                            .set(RCourseContent::getDurationSeconds, fileTransDTO.getOutLength())
                            .set(RCourseContent::getRequiredViewSeconds, fileTransDTO.getOutLength())
                            .set(RCourseContent::getStoragePath, JacksonUtil.toJsonString(storagePaths))
                            .update();
                }
            }
    }

}
