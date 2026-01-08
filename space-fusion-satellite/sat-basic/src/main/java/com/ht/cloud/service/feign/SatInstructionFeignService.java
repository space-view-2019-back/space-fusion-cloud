package com.ht.cloud.service.feign;

import com.ht.cloud.model.dto.ins.SyncInstructionDTO;
import com.ht.cloud.model.entity.BInstruction;
import com.ht.cloud.model.vo.InstructionTemplateParamVO;
import com.sf.core.model.bo.CommonResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;


/**
 * @author WangHuan
 * @date 2021年5月13日
 */
@FeignClient("sat-instruction")
public interface SatInstructionFeignService {

    /**
     * 根据卫星ID包装指令内容
     *
     * @param satelliteId 卫星id
     * @param content     待包装的指令内容
     * @param insType     指令类型
     * @return 包装好的指令内容
     */
    @PostMapping(value = "instruction/generateInstruction")
    CommonResponse<String> generateInstruction(@RequestParam("satelliteId") Long satelliteId, @RequestParam("content") String content, @RequestParam("insType") Integer insType);

    /**
     * 根据 指令模板包装 生成指令块
     *
     * @return 指令块
     */
    @PostMapping(value = "instruction/generateInstructionBlock")
    CommonResponse<String> generateInstructionBlock(@RequestBody Map<String, Object> paramMap);

    /**
     * 根据指令模板生成模板指令
     *
     * @param templateParam 指令模板生成所用入参对象
     */
    @PostMapping(value = "instructionTemplate/generateCustomTemplateInstruction")
    CommonResponse<List<String>> generateCustomTemplateInstruction(@RequestBody InstructionTemplateParamVO templateParam);

    /**
     * 根据卫星ID获取指令模板及模板详情
     *
     * @param satelliteId  卫星id
     * @param templateType 任务指令模板类型，详见TemplateTypeEnum
     */
    @PostMapping(value = "instructionTemplate/getInstructionTemplateDetails")
    CommonResponse<Object> getInstructionTemplateDetails(@RequestParam("satelliteId") Long satelliteId, @RequestParam("templateType") Integer templateType);

    @GetMapping(value = "/instructionApplication/sendAcceptResult")
    CommonResponse<Object> sendAcceptResult(@RequestParam("dataId") Long dataId);

    @PostMapping(value = "instruction/syncInstruction")
    CommonResponse<String> syncInstruction(@RequestBody SyncInstructionDTO syncInstructionDTO);
}
