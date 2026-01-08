package com.ht.cloud.model.bo;

import com.ht.cloud.model.entity.BBlockCategory;
import com.ht.cloud.model.entity.BInstruction;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.AESUtil;
import com.sf.core.utils.FileUtil;
import com.sf.core.utils.JacksonUtil;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * @program: sat-manager-cloud
 * @description: 指令工厂
 * @author: JiachengLai
 * @create: 2021-05-09
 **/

@Slf4j
@Data
public class InstructionFactory {
    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 卫星指令生成类
     */
    private BaseInstruction baseInstruction;

    public InstructionFactory(Long satelliteId) {
        BSatellite satellite = ServiceUtil.instance.getSatelliteService().getById(satelliteId);

        if (satellite == null) {
           throw new InvalidParamException(String.format("构造指令生成类时，传入的卫星id(%s)不存在", satelliteId));
        }
        String methodCodeMapJson = satellite.getInstructionMethodCodeMap();
        Map<String, String> methodCodeMap = JacksonUtil.parseObject(methodCodeMapJson, Map.class);
        baseInstruction = new NormalInstruction(satellite.getSignCode(), satellite.getInstructionSatelliteCode(),
                satellite.getInstructionXorKey(), methodCodeMap, satellite.getBaseTime());
    }

    /**
     * 生成直接指令
     *
     * @param directIns 直接指令码
     */
    public String generateDirectInstructionFrame(String directIns) {
        return baseInstruction.generateDirectInstructionFrame(directIns);
    }

    /**
     * 生成直接指令
     *
     * @param directInsId 直接指令id
     */
    public String generateDirectInstructionFrame(Long directInsId) {
        BInstruction instruction = ServiceUtil.instance.getInstructionService().getById(directInsId);
        if (instruction == null) {
           throw new InvalidParamException("不存在此指令id");
        }
        return this.generateDirectInstructionFrame(instruction.getContent());
    }

    /**
     * 生成间接指令（遥控注入数据）
     *
     * @param indirectInsId 间接指令码指令id
     */
    public String generateIndirectInstructionBlock(Long indirectInsId) {
        BInstruction instruction = ServiceUtil.instance.getInstructionService().getById(indirectInsId);
        if (instruction == null) {
           throw new InvalidParamException("不存在此指令id");
        }
        return baseInstruction.generateIndirectInstructionBlock(instruction.getContent());
    }

    /**
     * 生成间接指令（遥控注入数据）
     *
     * @param indirectIns 间接指令码
     */
    public String generateIndirectInstructionBlock(String indirectIns) {
        return baseInstruction.generateIndirectInstructionBlock(indirectIns);
    }

    /**
     * 生成间接指令（注入数据遥控帧格式）
     *
     * @param indirectIns 间接指令码
     */
    public String generateIndirectInstructionFrame(String indirectIns) {
        return baseInstruction.generateIndirectInstructionFrame(indirectIns);
    }

    /**
     * 生成间接指令（注入数据遥控帧格式）
     *
     * @param indirectInsId 间接指令码指令id
     */
    public String generateIndirectInstructionFrame(Long indirectInsId) {
        BInstruction instruction = ServiceUtil.instance.getInstructionService().getById(indirectInsId);
        if (instruction == null) {
           throw new InvalidParamException("不存在此指令id");
        }
        return this.generateIndirectInstructionFrame(instruction.getContent());
    }

    /**
     * 根据UploadInstruction生成数据块
     */
    public String generateDataBlock(UploadInstruction instruction) {
        return baseInstruction.generateDataBlock(instruction);
    }

    /**
     * “遥控注入数据“转“注入数据遥控帧”（用于前端页面自定义数据块或数据库中数据块发送）
     *
     * @param data 指令块
     */
    public String generateRemoteControlFrame(String data) {
        return baseInstruction.generateRemoteControlFrame(data);
    }

    /**
     * 根据指令模板生成模板指令（遥控注入数据）
     *
     * @param templateId 指令模板id
     * @param startTime  任务开始时间
     * @param endTime    任务结束时间
     */
    public List<String> generateTemplateInstruction(Long templateId, LocalDateTime startTime, LocalDateTime endTime, Map<Long, String> idSelectedOptionMap) {
        return baseInstruction.generateTemplateInstruction(templateId, startTime, endTime, idSelectedOptionMap);
    }

    /**
     * 根据指令模板生成模板指令（遥控注入数据）
     *
     * @param blockCategories 指令模板内容
     * @param startTime       任务开始时间
     * @param endTime         任务结束时间
     */
    public List<String> generateTemplateInstruction(List<BBlockCategory> blockCategories, LocalDateTime startTime, LocalDateTime endTime, Map<Long, String> idSelectedOptionMap) {
        return baseInstruction.generateTemplateInstruction(blockCategories, startTime, endTime, idSelectedOptionMap);
    }


    /**
     * 根据指令模板生成模板指令（注入数据遥控帧格式）
     *
     * @param templateId 指令模板id
     * @param startTime  任务开始时间
     * @param endTime    任务结束时间
     */
    // public List<String> generateTemplateInstructionFrame(Long templateId, String startTime, String endTime, Map<Long, String> idSelectedOptionMap) {
    //     List<String> templateInstructionFrameList = new ArrayList<>();
    //     this.generateTemplateInstruction(templateId, startTime, endTime, idSelectedOptionMap).forEach(block -> {
    //         templateInstructionFrameList.add(this.generateIndirectInstructionFrame(block));
    //     });
    //     return templateInstructionFrameList;
    // }
    public static void main(String[] args) {


        FileUtil.readLines(new File("D:\\test\\ccc.txt"), StandardCharsets.UTF_8).forEach(item->{
            String[] datas =  item.split("@");
            log.info("Code: {} Name:{} ,指令码 {}",datas[0],datas[1],AESUtil.decrypt(datas[2]));
        });

    }
}
