package com.sf.suite.config;

import cn.hutool.core.util.ObjectUtil;
import com.sf.core.utils.FileUtil;
import com.sf.core.utils.StrUtil;
import com.sf.suite.util.PdfConverterUtil;
import com.sf.core.constant.SfCoreRedisGlobalConstant;
import com.sf.core.model.dto.file.FileTransDTO;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import com.sf.suite.service.LibreOfficeConversionService;
import com.sf.suite.util.VideoConverterUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import ws.schild.jave.EncoderException;

import java.io.File;
import java.io.IOException;
import java.util.List;

@Slf4j
@Component
public class LibreOfficeHandleMessageReceiver {

    @Autowired
    private IRedisService redisService;

    @Autowired
    private LibreOfficeConversionService libreOfficeConversionService;

    private String WINDOWS_PATH = "Z:\\space-fusion\\training_data\\",MAPPING_PATH = "/mnt/data/training_data/";

    public void receiveMessage(String handleKey, String channel) {
        handleKey = handleKey.replaceAll("\"","");
        Object redObj =  redisService.hGet(SfCoreRedisGlobalConstant.HASH_SMC_SF_CORE_LIBRE_OFFICE_TRANS,handleKey);
        if(ObjectUtil.isNotNull(redObj)){
            FileTransDTO fileTransDTO =  JacksonUtil.parseObject(redObj.toString(), FileTransDTO.class);
            fileTransDTO.setSrcFile(WINDOWS_PATH + FileUtil.getName(fileTransDTO.getSrcFile()));
            if(ObjectUtil.isNotNull(fileTransDTO)){
                try{
                    handleMessage(fileTransDTO);
                    if(StrUtil.isNotBlank(fileTransDTO.getOutFile())){
                        fileTransDTO.setOutFile(MAPPING_PATH + FileUtil.getName(fileTransDTO.getOutFile()));
                        redisService.hSet(SfCoreRedisGlobalConstant.HASH_SMC_SF_CORE_LIBRE_OFFICE_TRANS,handleKey,JacksonUtil.toJsonString(fileTransDTO));
                        redisService.convertAndSend(SfCoreRedisGlobalConstant.TOPIC_LIBRE_OFFICE_TRANS_HANDLE_RESULT,handleKey);
                    }
                } catch (Exception e) {
                    log.error("处理失败 {}", redObj, e);
                }
            }
        }
    }

    public void handleMessage(FileTransDTO fileTransDTO) throws Exception {
        File srcFile = new File(fileTransDTO.getSrcFile()),retFile = null;
        switch (fileTransDTO.getTransType()){
            case WORD_PDF_PNG -> retFile=  handleWordPdfPng(srcFile,fileTransDTO);
            case VIDEO_MP4_H_364 -> retFile = handleMp4H264(srcFile,fileTransDTO);
        }
        if(ObjectUtil.isNotNull(retFile)){
            fileTransDTO.setOutFile(retFile.getPath());
        }
    }

    private File handleMp4H264(File srcFile,FileTransDTO fileTransDTO) throws EncoderException {
        File  outFile =  VideoConverterUtil.convertToH264Mp4(srcFile);
        fileTransDTO.setOutLength(VideoConverterUtil.getVideoDuration(outFile));
        return outFile;
    }

    private File handleWordPdfPng(File srcFile,FileTransDTO fileTransDTO) throws Exception {
        File outFile = libreOfficeConversionService.convertPdfFile(srcFile);
        if(ObjectUtil.isNotNull(outFile)){
            File fotFile =  PdfConverterUtil.convert(outFile, 240);
            fileTransDTO.setOutLength((long) FileUtil.ls(fotFile.getPath()).length);
            return fotFile;
        }
        return null;
    }

    public static void main(String[] args) {
        String path = "w://1963088964879421440";
        File folder = new File(path);
        folder.isDirectory();
        System.out.println(1);
    }

}
