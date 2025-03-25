package com.ht.cloud.controller;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.enums.ProcessStatusEnum;
import com.ht.cloud.model.dto.official.SaveOfficialReviewDTO;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.vo.ProcessNodeVo;
import com.ht.cloud.service.*;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;


/**
 * 公文传阅控制器
 * 处理公文传阅审批流程相关的请求
 *
 * @author Claude
 */
@Slf4j
@RestController
@RequestMapping("/officialReview")
@SatPermission(apiDesc = "公文传阅", satellite = false)
public class OfficialReviewController {

    /**
     * 流程模板服务
     */
    @Autowired
    private IBProcessTemplateService processTemplateService;

    /**
     * 公文发布服务
     */
    @Autowired
    private IBOfficialReleaseService officialReleaseService;

    /**
     * 公文发布服务
     */
    @Autowired
    private IBOfficialReviewService officialReviewService;

    /**
     * 流程服务
     */
    @Autowired
    private IBProcessService processService;

    /**
     * 流程节点服务
     */
    @Autowired
    private IRProcessNodeService processNodeService;

    /**
     * 发起传阅审批流程
     *
     * @param processDTO 公文审批流程数据传输对象，包含节点信息和公文内容
     * @return 处理后的流程节点列表
     */
    @SatPermission(apiDesc = "发起传阅审批", satellite = false)
    @PostMapping("/submit")
    public CommonResponse<List<ProcessNodeVo>> submit(@RequestBody @Valid SaveOfficialReviewDTO processDTO) {
        // 验证节点信息
        EntityValidateUtil.valid(processDTO.getNodeVos());

        // 获取并验证流程模板
        BProcessTemplate processTemplate = processTemplateService.getById(processDTO.getNodeVos().getFirst().getTemplateId());
        if (ObjectUtil.isNull(processTemplate)) {
            return CommonResponse.errorID();
        }

        // 获取并验证流程模板
        BOfficialRelease officialRelease = officialReleaseService.getById(processDTO.getReleaseId());
        if (ObjectUtil.isNull(officialRelease)) {
            return CommonResponse.errorID();
        }

        // 获取当前登录用户ID
        Long loginId = SpaceFusionStpUtil.getLoginId();
        // 验证模板配置并获取处理后的流程节点
        List<ProcessNodeVo> processNodeVos = processTemplateService.validTemplateConfig(processTemplate.getId(), processDTO.getNodeVos(), loginId);

        // 转换并创建公文发布实体
        BOfficialReview officialReview = processDTO.transEty(officialRelease, loginId);
        // 创建流程实体
        BProcess process = processDTO.transProcessEty(processTemplate, officialReview, officialRelease, loginId);
        process.setRefInfo(JacksonUtil.toJsonString(officialReview));

        // 构建流程节点列表
        List<RProcessNode> processNodes = new ArrayList<>();
        processNodeVos.forEach(processNodeVo -> {
            processNodeVo.getHandleInfos().forEach(handleInfo -> {
                processNodes.add(processNodeVo.tranEty(process.getId(), handleInfo.getId()));
            });
        });

        List<Long> userIdList = new ArrayList<>();
        processNodes.forEach(processNode -> {
            if (processNode.getSequence() == 1) {
                processNode.setNodeStatus(ProcessStatusEnum.IN_PROGRESS);
                userIdList.add(processNode.getHandleBy());
            }
        });
        process.setHandleSequence(1);
        // 保存公文、流程和节点信息
        officialReviewService.save(officialReview);
        processService.save(process);
        processNodeService.saveBatch(processNodes);
        // 处理钉钉消息通知
        if (processDTO.isSendDing()) {
            // 转发消息
        }
        // 给自己也转一份
        userIdList.add(loginId);
        processNodeService.sendCardMessage(process.getId(), userIdList);
        return CommonResponse.success();
    }
}