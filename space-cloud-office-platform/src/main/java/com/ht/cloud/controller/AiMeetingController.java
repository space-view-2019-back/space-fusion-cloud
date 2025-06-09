package com.ht.cloud.controller;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.constant.OaCustomDictGlobalConstant;
import com.ht.cloud.model.dto.meeting.extract.MeetingContentExtractDTO;
import com.ht.cloud.model.dto.meeting.extract.QueryAiMeetingDTO;
import com.ht.cloud.model.dto.meeting.extract.UpdateMeetingContentDTO;
import com.ht.cloud.model.dto.meeting.extract.UpdateMeetingSubjectDTO;
import com.ht.cloud.model.entity.BAiMeetingAudio;
import com.ht.cloud.model.entity.BMeetingAudioAnalyzeRecord;
import com.ht.cloud.model.vo.meeting.MeetingAudioVo;
import com.ht.cloud.service.IBAiMeetingAudioService;
import com.ht.cloud.service.IBMeetingAudioAnalyzeRecordService;
import com.ht.cloud.service.IDCustomDictService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.ht.cloud.utils.MeetingExtractUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.file.RemoteFileCfg;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.FileUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.SpringUtil;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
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
    private IBMeetingAudioAnalyzeRecordService meetingAudioAnalyzeRecordService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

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
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        dataPage.getRecords().forEach(data -> {
            data.setFilePath(hostPath + data.getFileName());
            data.setExtractResultObj(JacksonUtil.parseObject(data.getExtractResult(), MeetingContentExtractDTO.class));
            data.setCreatInfo(userBasicInfoVoMap.get(data.getCreateBy()));
            data.setFileLength(new File(data.getFilePath()).length());
            data.setFilePath(null);
        });
        return CommonResponse.success(dataPage);
    }


    /**
     *  获取视频流信息
     * @param dataId 数据ID
     * @param rangeHeader　范围信息
     * @return
     * @throws IOException
     */
    @GetMapping("/audio/{dataId}")
    public ResponseEntity getAudioSteam(
            @PathVariable Long dataId,
            @RequestHeader(value = "Range", required = false) String rangeHeader) throws IOException {

        BAiMeetingAudio aiMeetingAudio = aiMeetingAudioService.getById(dataId);
        if(ObjectUtil.isNull(aiMeetingAudio)){
            throw  new InvalidParamException("error ID");
        }

        File audioFile = new File(aiMeetingAudio.getFilePath());
        long fileLength = audioFile.length();
        long start = 0;
        long end = fileLength - 1;

        if (rangeHeader != null && rangeHeader.startsWith("bytes=")) {
            String[] ranges = rangeHeader.substring(6).split("-");
            start = Long.parseLong(ranges[0]);
            if (ranges.length > 1 && !ranges[1].isEmpty()) {
                end = Long.parseLong(ranges[1]);
            }
        }

        long contentLength = end - start + 1;
        InputStream inputStream = new FileInputStream(audioFile);
        inputStream.skip(start);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaTypeFactory.getMediaType(audioFile.getName()).orElse(MediaType.APPLICATION_OCTET_STREAM));
        headers.set("Accept-Ranges", "bytes");
        headers.set("Content-Range", "bytes " + start + "-" + end + "/" + fileLength);
        headers.setContentLength(contentLength);
        return ResponseEntity.status(HttpStatus.PARTIAL_CONTENT)
                .headers(headers)
                .contentLength(contentLength)
                .body(new InputStreamResource(inputStream));
    }


    /**
     * 文案重提取
     */
    @SatPermission(apiDesc = "文案重提取", satellite = false)
    @GetMapping("/reExtract")
    public CommonResponse<List<MeetingAudioVo>> reExtract(@RequestParam Long dataId) {
        aiMeetingAudioService.reExtract(dataId);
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
     * @param dataId
     * @return
     */
    @SatPermission(apiDesc = "内容显示", satellite = false)
    @GetMapping("/audioContent")
    public CommonResponse<List<BMeetingAudioAnalyzeRecord>> audioContent(@RequestParam Long dataId) {
        return CommonResponse.success(meetingAudioAnalyzeRecordService.lambdaQuery()
                .eq(BMeetingAudioAnalyzeRecord::getAudioId, dataId)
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

    /**
     * 语音记录删除
     * @param dataId
     * @return
     */
    @SatPermission(apiDesc = "语音记录删除", satellite = false)
    @GetMapping("/delete")
    public CommonResponse<MeetingContentExtractDTO> delete(@RequestParam Long dataId) {
        aiMeetingAudioService.removeById(dataId);
        return CommonResponse.success();
    }

    /**
     * 语音提取
     * @param dataId
     * @return
     */
    @SatPermission(apiDesc = "语音提取", satellite = false)
    @GetMapping("/extractAudio")
    public CommonResponse<?> extractAudio(@RequestParam Long dataId) {
        BAiMeetingAudio aiMeetingAudio = aiMeetingAudioService.getById(dataId);
        if(ObjectUtil.isNull(aiMeetingAudio)){
            return CommonResponse.errorID();
        }
        log.info("{}调用语音提取",SpaceFusionStpUtil.getLoginInfo().getUsername());
        aiMeetingAudioService.extractAudio(aiMeetingAudio);
        aiMeetingAudioService.lambdaUpdate()
                .set(BAiMeetingAudio::getHandleAt, aiMeetingAudio.getHandleAt())
                .set(BAiMeetingAudio::getHandleEndAt, null)
                .eq(BAiMeetingAudio::getId, dataId).update();
        return CommonResponse.success();
    }

    @SatPermission(apiDesc = "test", satellite = false,type = ApiTypeEnum.OPEN_API)
    @PostMapping("/test")
    public CommonResponse<?> test() {
        BAiMeetingAudio aiMeetingAudio = aiMeetingAudioService.getById(Long.parseLong("1927923442106433537"));
        meetingAudioAnalyzeRecordService.saveBatch(MeetingExtractUtil.extMeetingRecprd(aiMeetingAudio.getHandleFilePath(), aiMeetingAudio.getId()));
        return CommonResponse.success();
    }

}