package com.ht.cloud.controller;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.constant.OaCustomDictGlobalConstant;
import com.ht.cloud.constant.OaRedisGlobalConstant;
import com.ht.cloud.model.dto.meeting.extract.MeetingContentExtractDTO;
import com.ht.cloud.model.dto.meeting.extract.QueryAiMeetingDTO;
import com.ht.cloud.model.dto.meeting.stream.AudioStreamHandleDTO;
import com.ht.cloud.model.entity.BAiMeetingAudio;
import com.ht.cloud.model.vo.meeting.MeetingAudioVo;
import com.ht.cloud.service.IBAiMeetingAudioService;
import com.ht.cloud.service.IDCustomDictService;
import com.ht.cloud.utils.MeetingExtractUtil;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.constant.SfCoreSystemGlobalConstant;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.file.RemoteFileCfg;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.FileUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.SpringUtil;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.time.LocalDateTime;
import java.util.List;

/**
 * AI会议处理
 */

@Slf4j
@RestController
@RequestMapping("/aiMeeting")
@SatPermission(apiDesc = "AI会议", satellite = false)
public class AiMeetingController {

    /**
     * 流程模板服务
     */
    @Autowired
    private IBAiMeetingAudioService aiMeetingAudioService;

    /**
     * 流程模板服务
     */
    @Autowired
    private IRedisService redisService;

    private final List<String> accessSuffix = StrUtil.split("mp3|wav|flac|ogg|m4a|aac|wma|opus|alac|amr|aiff|pcm","|");

    /**
     * 文件远程上传
     *
     * @param systemId
     * @param file
     * @return
     */
    @PostMapping("/addRemoteFile")
    @SatPermission(apiDesc = "远程文件上传", satellite = false)
    public CommonResponse<String> addFile(
            @RequestParam Long systemId,
            @RequestParam MultipartFile file) {
        //这里后面要根据系统部署在不同位置，要进行不同的存储
        String prefix = FileUtil.getSuffix(file.getOriginalFilename());
        if(!accessSuffix.contains(prefix)){
            return  CommonResponse.error("不支持的文件拓展:"+prefix);
        }
        String storagePath = SpringUtil.getBean(IDCustomDictService.class).getObject(OaCustomDictGlobalConstant.LOCK_MEETING_DING_ROBOT_CONFIG, RemoteFileCfg.class).getStoragePath();
        File tempFile = new File(storagePath + IdUtil.getSnowflake().nextIdStr() + "_" + file.getOriginalFilename());
        /* 文件写入  */
        if (ObjectUtil.isNotNull(file)) {
            try {
                file.transferTo(tempFile);
                log.info("接收成功 {} ===>> {}", file.getOriginalFilename(), tempFile.getPath());
            } catch (IOException e) {
                log.error("报告上传失败！", e);
            }
        }
        BAiMeetingAudio  aiMeetingAudio = new BAiMeetingAudio(tempFile.getName(),tempFile.getPath(),SpaceFusionStpUtil.getLoginId());
        aiMeetingAudioService.saveAudio(aiMeetingAudio);
        return CommonResponse.success();
    }


    /**
     * 分页查询录音信息
     *
     * @param queryDto 查询条件，包含分页参数和筛选条件
     * @return 分页查询录音信息列表
     */
    @SatPermission(apiDesc = "公文查询-分页", satellite = false)
    @PostMapping("/listPage")
    public CommonResponse<Page<BAiMeetingAudio>> listPage(@RequestBody @Valid QueryAiMeetingDTO queryDto) {
        if(SpaceFusionStpUtil.isCommonUser()){
            queryDto.setUserId(SpaceFusionStpUtil.getLoginId());
        }else {
            queryDto.setUserId(null);
        }
        String hostPath = SpringUtil.getBean(IDCustomDictService.class).getObject(OaCustomDictGlobalConstant.REMOTE_AUDIO_FILE_CFG, RemoteFileCfg.class).getHostPath();
        Page<BAiMeetingAudio> dataPage = aiMeetingAudioService.listPage(queryDto);
        dataPage.getRecords().forEach(data -> {
            data.setFilePath(hostPath + data.getFileName());
            data.setExtractResultObj(JacksonUtil.parseObject(data.getExtractResult(), MeetingContentExtractDTO.class));
        });
        return CommonResponse.success(dataPage);
    }

    /**
     * 文案重提取
     */
    @SatPermission(apiDesc = "文案重提取", satellite = false)
    @GetMapping("/reExtract")
    public CommonResponse<List<MeetingAudioVo>> reExtract(@RequestParam Long dataId) {
        VirtualThreadExecutorSingleton.getInstance().execute(()->{
            aiMeetingAudioService.reExtract(dataId);
        });
        return CommonResponse.success();
    }

    /**
     * 获取语音原文内容
     * @param dataId
     * @return
     */
    @SatPermission(apiDesc = "内容显示", satellite = false)
    @GetMapping("/audioContent")
    public CommonResponse<List<MeetingAudioVo>> audioContent(@RequestParam Long dataId) {
        BAiMeetingAudio aiMeetingAudio = aiMeetingAudioService.getById(dataId);
        if(ObjectUtil.isNull(aiMeetingAudio)){
            return CommonResponse.errorID();
        }
        return CommonResponse.success(MeetingExtractUtil.showMeetingContent(aiMeetingAudio.getHandleFilePath()));
    }

    /**
     * 原文提取展示
     * @param dataId
     * @return
     */
    @SatPermission(apiDesc = "原文提取展示", satellite = false)
    @GetMapping("/extractContent")
    public CommonResponse<MeetingContentExtractDTO> extractContent(@RequestParam Long dataId) {
        BAiMeetingAudio aiMeetingAudio = aiMeetingAudioService.getById(dataId);
        if(ObjectUtil.isNull(aiMeetingAudio)){
            return CommonResponse.errorID();
        }
        return CommonResponse.success(JacksonUtil.parseObject(aiMeetingAudio.getExtractResult(), MeetingContentExtractDTO.class));
    }

    @SatPermission(apiDesc = "test", satellite = false,type = ApiTypeEnum.OPEN_API)
    @PostMapping("/test")
    public CommonResponse<?> test() {
        redisService.convertAndSend(OaRedisGlobalConstant.TOPIC_OFFICE_AUDIO_STREAM_HANDLE, AudioStreamHandleDTO.makeEnd("1555462090354814978"));
        return CommonResponse.success();
    }

}