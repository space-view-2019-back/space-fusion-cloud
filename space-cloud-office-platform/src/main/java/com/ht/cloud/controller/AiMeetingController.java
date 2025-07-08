package com.ht.cloud.controller;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.constant.OaCustomDictGlobalConstant;
import com.ht.cloud.model.dto.meeting.extract.*;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.vo.meeting.MeetingAudioVo;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.file.RemoteFileCfg;
import com.sf.core.model.bo.user.LoginUserInfo;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.*;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * AI会议处理
 */

@Slf4j
@RestController
@RequestMapping("/aiMeeting")
@SatPermission(apiDesc = "AI会议", satellite = false)
public class AiMeetingController {

    @Autowired
    private IBAiMeetingAudioService aiMeetingAudioService;

    @Autowired
    private IBShareUrlService shareUrlService;

    @Autowired
    private IBMeetingService meetingService;

    @Autowired
    private IRMeetingRoomDeviceService roomDeviceService;

    @Autowired
    private IBMeetingAudioAnalyzeRecordService meetingAudioAnalyzeRecordService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    private final List<String> accessSuffix = StrUtil.split("mp3|wav|flac|ogg|m4a|aac|wma|opus|alac|amr|aiff|pcm", "|");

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
        if (!accessSuffix.contains(prefix)) {
            return CommonResponse.error("不支持的文件拓展:" + prefix);
        }
        String storagePath = SpringUtil.getBean(IDCustomDictService.class).getObject(OaCustomDictGlobalConstant.REMOTE_AUDIO_FILE_CFG, RemoteFileCfg.class).getStoragePath();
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
        BAiMeetingAudio aiMeetingAudio = new BAiMeetingAudio(tempFile.getName(), tempFile.getPath(), SpaceFusionStpUtil.getLoginId(),"");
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
        boolean isCommonUser = SpaceFusionStpUtil.isCommonUser();
        if (isCommonUser) {
            queryDto.setUserId(SpaceFusionStpUtil.getLoginId());
        } else {
            queryDto.setUserId(null);
        }
        String hostPath = SpringUtil.getBean(IDCustomDictService.class).getObject(OaCustomDictGlobalConstant.REMOTE_AUDIO_FILE_CFG, RemoteFileCfg.class).getHostPath();
        Page<BAiMeetingAudio> dataPage = aiMeetingAudioService.listPage(queryDto);
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        dataPage.getRecords().forEach(data -> {
            data.setExtractResultObj(JacksonUtil.parseObject(data.getExtractResult(), MeetingContentExtractDTO.class));
            data.setCreatInfo(userBasicInfoVoMap.get(data.getCreateBy()));
            data.setDelFlag(ObjectUtil.isNull(queryDto.getUserId()) || queryDto.getUserId().equals(data.getCreateBy()));
            data.setFilePath(hostPath + data.getFileName());
//            data.setCreateBy(null);
        });
        return CommonResponse.success(dataPage);
    }


    /**
     * 文案重提取
     */
    @SatPermission(apiDesc = "文案重提取", satellite = false)
    @PostMapping("/reExtract")
    public CommonResponse<List<MeetingAudioVo>> reExtract(@RequestBody @Valid AiMeetingReExtDTO extDTO) {
        aiMeetingAudioService.reExtract(extDTO);
        return CommonResponse.success();
    }

    /**
     * 更新会议内容
     *
     * @param contentDTO 会议内容更新数据传输对象，包含需要更新的会议内容信息
     * @return CommonResponse<?> 更新操作的响应结果
     */
    @SatPermission(apiDesc = "内容更新", satellite = false)
    @PostMapping("/updateContent")
    public CommonResponse<?> updateContent(@RequestBody @Valid UpdateMeetingContentDTO contentDTO) {
        return CommonResponse.success(aiMeetingAudioService.updateContent(contentDTO));
    }

    /**
     * 关联会议记录
     *
     * @param joinMeetingRecordDTO
     * @return
     */
    @SatPermission(apiDesc = "关联会议记录", satellite = false)
    @PostMapping("/joinMeetingRecord")
    public CommonResponse<?> joinMeetingRecord(@RequestBody @Valid JoinMeetingRecordDTO joinMeetingRecordDTO) {
        BAiMeetingAudio meetingAudio = aiMeetingAudioService.getById(joinMeetingRecordDTO.getAudioId());
        if (ObjectUtil.isNull(meetingAudio)) {
            return CommonResponse.error("audioId");
        }
        BMeeting meeting = meetingService.getById(joinMeetingRecordDTO.getMeetingRecordId());
        if (ObjectUtil.isNull(meeting)) {
            return CommonResponse.error("meetingRecordId");
        }
        if(roomDeviceService.lambdaQuery().eq(RMeetingRoomDevice::getDeviceId,9L)
                .eq(RMeetingRoomDevice::getMeetingRoomId,meeting.getMeetingRoomId()).count() < 1){
            return CommonResponse.error("当前会议室不支持语言录入");
        }
        aiMeetingAudioService.joinMeetingRecord(joinMeetingRecordDTO);
        return CommonResponse.success();
    }

    /**
     * 会议纪要内容回显(md)
     *
     * @param audioId
     * @return
     */
    @SatPermission(apiDesc = "会议纪要内容回显(md)", satellite = false,type=ApiTypeEnum.WHITE_API)
    @GetMapping("/meetingSummaryMd")
    public CommonResponse<String> meetingSummaryMd(@RequestParam String audioId) {
        BAiMeetingAudio meetingAudio = aiMeetingAudioService.getById(validDataId(audioId));
        if (ObjectUtil.isNull(meetingAudio)) {
            return CommonResponse.error("audioId");
        }
        return CommonResponse.success(meetingAudio.getMeetingSummaryMd());
    }

    /**
     * 会议纪要内容保存
     * @param saveMeetingSummaryMdDTO
     * @return
     */
    @SatPermission(apiDesc = "会议纪要内容保存(md)", satellite = false)
    @PostMapping("/saveMeetingSummaryMd")
    public CommonResponse<String> saveMeetingSummaryMd(@Valid @RequestBody SaveMeetingSummaryMdDTO saveMeetingSummaryMdDTO) {
        BAiMeetingAudio meetingAudio = aiMeetingAudioService.getById(saveMeetingSummaryMdDTO.getAudioId());
        if (ObjectUtil.isNull(meetingAudio)) {
            return CommonResponse.error("audioId");
        }
        aiMeetingAudioService.lambdaUpdate()
                .eq(BAiMeetingAudio::getId,saveMeetingSummaryMdDTO.getAudioId())
                .set(BAiMeetingAudio::getMeetingSummaryMd,saveMeetingSummaryMdDTO.getMeetingSummaryMd())
                .update();
        return CommonResponse.success();
    }

    /**
     * 更新会议主题
     *
     * @return CommonResponse<?> 更新操作的响应结果
     */
    @SatPermission(apiDesc = "更新会议主题", satellite = false)
    @PostMapping("/updateSubject")
    public CommonResponse<?> updateSubject(@RequestBody @Valid UpdateMeetingSubjectDTO subjectDTO) {
        aiMeetingAudioService.lambdaUpdate().eq(BAiMeetingAudio::getId, subjectDTO.getAudioId())
                .set(BAiMeetingAudio::getSubject, subjectDTO.getSubject()).update();
        return CommonResponse.success();
    }

    /**
     * 获取语音原文内容
     *
     * @param dataId
     * @return
     */
    @SatPermission(apiDesc = "内容显示", satellite = false,type=ApiTypeEnum.WHITE_API)
    @GetMapping("/audioContent")
    public CommonResponse<List<BMeetingAudioAnalyzeRecord>> audioContent(@RequestParam String dataId) {
        return CommonResponse.success(meetingAudioAnalyzeRecordService.lambdaQuery()
                .eq(BMeetingAudioAnalyzeRecord::getAudioId, validDataId(dataId))
                .select(BMeetingAudioAnalyzeRecord::getSpeaker
                        , BMeetingAudioAnalyzeRecord::getTime
                        , BMeetingAudioAnalyzeRecord::getTimeIdx
                        , BMeetingAudioAnalyzeRecord::getContent
                        , BMeetingAudioAnalyzeRecord::getAudioId
                        , BMeetingAudioAnalyzeRecord::getId
                )
                .orderByAsc(BMeetingAudioAnalyzeRecord::getId).list()
        );
    }

    /**
     * AI总结更新
     *
     * @param extractDTO
     * @return
     */
    @SatPermission(apiDesc = "AI总结更新", satellite = false)
    @PostMapping("/updateExtractContent")
    public CommonResponse<MeetingContentExtractDTO> extractContent(@RequestBody @Valid MeetingContentExtractDTO extractDTO) {
        BAiMeetingAudio aiMeetingAudio = aiMeetingAudioService.getById(extractDTO.getDataId());
        if (ObjectUtil.isNull(aiMeetingAudio)) {
            return CommonResponse.errorID();
        }
        aiMeetingAudioService.lambdaUpdate().eq(BAiMeetingAudio::getId,extractDTO.getDataId())
                .set(BAiMeetingAudio::getExtractResult,JacksonUtil.toJsonString(extractDTO))
                .update();
        return CommonResponse.success(extractDTO);
    }

    /**
     * 原文提取展示
     *
     * @param dataId
     * @return
     */
    @SatPermission(apiDesc = "原文提取展示", satellite = false,type=ApiTypeEnum.WHITE_API)
    @GetMapping("/extractContent")
    public CommonResponse<MeetingContentExtractDTO> extractContent(@RequestParam String dataId) {
        BAiMeetingAudio aiMeetingAudio = aiMeetingAudioService.getById(validDataId(dataId));
        if (ObjectUtil.isNull(aiMeetingAudio)) {
            return CommonResponse.errorID();
        }
        MeetingContentExtractDTO extractDTO =  JacksonUtil.parseObject(aiMeetingAudio.getExtractResult(), MeetingContentExtractDTO.class);
        if(ObjectUtil.isNotNull(extractDTO)){
            extractDTO.setSubject(aiMeetingAudio.getSubject());
            extractDTO.setMeetingSummaryMd(aiMeetingAudio.getMeetingSummaryMd());
        }
        return CommonResponse.success(extractDTO);
    }


    private Long validDataId(String dataId){
        try{
            StpUtil.checkLogin();
            try{
                return Long.parseLong(dataId);
            }catch (Exception ie){
                throw  new InvalidParamException("dataID错误");
            }
        }catch (Exception e){
            //如果没有登录，走AES解密
            BShareUrl shareUrl =   JacksonUtil.parseObject(AESUtil.decrypt(dataId), BShareUrl.class);
            if(ObjectUtil.isNull(shareUrl)
                    ||  ObjectUtil.isNull(shareUrl.getId())){
                throw  new InvalidParamException("dataID异常");
            }
            log.info("{}分享的地址请求",shareUrl.getCacheUser());
            return  shareUrl.getRefId();
        }
    }

    /**
     * 语音记录删除
     *
     * @param dataId
     * @return
     */
    @SatPermission(apiDesc = "语音记录删除", satellite = false)
    @GetMapping("/delete")
    public CommonResponse<MeetingContentExtractDTO> delete(@RequestParam Long dataId) {
        aiMeetingAudioService.lambdaUpdate()
                .eq(BAiMeetingAudio::getId, dataId)
                .eq(SpaceFusionStpUtil.isCommonUser(), BAiMeetingAudio::getCreateBy, SpaceFusionStpUtil.getLoginId())
                .remove();
        return CommonResponse.success();
    }

    /**
     * 语音提取
     *
     * @param dataId
     * @return
     */
    @SatPermission(apiDesc = "语音提取", satellite = false)
    @GetMapping("/extractAudio")
    public CommonResponse<?> extractAudio(@RequestParam Long dataId) {
        BAiMeetingAudio aiMeetingAudio = aiMeetingAudioService.getById(dataId);
        if (ObjectUtil.isNull(aiMeetingAudio)) {
            return CommonResponse.errorID();
        }
        log.info("{}调用语音提取", SpaceFusionStpUtil.getLoginInfo().getUsername());
        aiMeetingAudioService.extractAudio(aiMeetingAudio);
        aiMeetingAudioService.lambdaUpdate()
                .set(BAiMeetingAudio::getHandleAt, aiMeetingAudio.getHandleAt())
                .set(BAiMeetingAudio::getHandleEndAt, null)
                .eq(BAiMeetingAudio::getId, dataId).update();
        return CommonResponse.success();
    }

    /**
     * 分享参数形成
     * @param dataId
     * @return
     */
    @SatPermission(apiDesc = "分享参数形成", satellite = false)
    @GetMapping("/generateShareParams")
    public CommonResponse<String> generateShareParams(@RequestParam Long dataId) {
        BAiMeetingAudio aiMeetingAudio = aiMeetingAudioService.getById(dataId);
        if (ObjectUtil.isNull(aiMeetingAudio)) {
            return CommonResponse.errorID();
        }
        LoginUserInfo user = SpaceFusionStpUtil.getLoginInfo();
        log.info("{}分享链接 {}", user.getUsername(),aiMeetingAudio.getSubject());
        BShareUrl shareUrl = new BShareUrl(dataId,user);
        shareUrlService.save(shareUrl);
        return CommonResponse.success(shareUrl.generateAesKey());
    }


    @Autowired
    private  LibreOfficeConversionService libreOfficeConversionService;

    @SatPermission(apiDesc = "test", satellite = false, type = ApiTypeEnum.OPEN_API)
    @GetMapping("/test")
    public CommonResponse<?> test() {
        String rootPath = "D:\\document\\satellite\\irss\\" ,filePath1 = rootPath+"IRSS-1卫星遥控指令及发送要求20240925（公开）.doc" ,filePath2 = rootPath+"TRNS_IRSS-1卫星遥控指令及发送要求20240925（公开）.pdf";
        libreOfficeConversionService.convertPdfFile(new File(filePath1), new File(filePath2));
        return CommonResponse.success();
    }

}