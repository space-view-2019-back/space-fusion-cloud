package com.ht.cloud.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.rag.QueryRagDatasetDTO;
import com.ht.cloud.model.dto.rag.SaveRagDatasetDTO;
import com.ht.cloud.model.dto.rag.UpdateRagChatAssistantDatasetDTO;
import com.ht.cloud.model.entity.RRagUserChatAssistant;
import com.ht.cloud.model.vo.rag.BRagDatasetPageVo;
import com.ht.cloud.service.IBRagDatasetService;
import com.ht.cloud.service.IRRagUserChatAssistantService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.dto.rag.AddNewRagAssistantDTO;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 知识库助手管理控制器
 * @author Claude
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "知识库助手管理控制器", satellite = false)
@RequestMapping("/ragUserChatAssistant")
public class RagUserChatAssistantController {

    @Autowired
    private IRRagUserChatAssistantService ragUserChatAssistantService;

    /**
     * 新用户新增助手
     */
    @SatPermission(apiDesc = "新用户新增助手", satellite = false, type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/addNewRagAssistant")
    public CommonResponse<?> addNewRagAssistant(@RequestParam("name") String name, @RequestParam("userId") Long userId) {
        try{
            ragUserChatAssistantService.createChatAssistant(name + "的聊天助手", new ArrayList<>(), userId);
        } catch (Exception e) {
            log.error(name + "创建聊天助手失败,userId:" + userId, e);
        }
        return CommonResponse.success();
    }

    /**
     * 新用户新增助手List
     */
    @SatPermission(apiDesc = "新用户新增助手List", satellite = false, type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/addNewRagAssistantList")
    public CommonResponse<?> addNewRagAssistantList(@RequestBody List<AddNewRagAssistantDTO> list) {
        list.forEach(item -> {
            String name = item.getName();
            Long userId = item.getUserId();
            try{
                ragUserChatAssistantService.createChatAssistant(name + "的聊天助手", new ArrayList<>(), userId);
            } catch (Exception e) {
                log.error(name + "创建聊天助手失败,userId:" + userId, e);
            }
        });
        return CommonResponse.success();
    }

    /**
     * 查询助手id，不需要传参
     */
    @SatPermission(apiDesc = "查询助手id，不需要传参", satellite = false)
    @PostMapping("/queryRagAssistantId")
    public CommonResponse<String> queryRagAssistantId() {
        Long loginId = SpaceFusionStpUtil.getLoginId();
        RRagUserChatAssistant ragUserChatAssistant = ragUserChatAssistantService.lambdaQuery().eq(RRagUserChatAssistant::getUserId, loginId).one();
        if(Objects.isNull(ragUserChatAssistant)){
            return CommonResponse.error("当前用户未找到助手id，请联系管理员");
        }
        return CommonResponse.success(ragUserChatAssistant.getChatOutId());
    }


    /**
     * 更新聊天助手关联的知识库
     */
    @SatPermission(apiDesc = "更新聊天助手关联的知识库", satellite = false)
    @PostMapping("/updateChatAssistantDatasets")
    public CommonResponse<?> updateChatAssistantDatasets(@RequestBody @Valid UpdateRagChatAssistantDatasetDTO updateRagChatAssistantDatasetDTO) {
        try{
            CommonResponse<?> commonResponse = ragUserChatAssistantService.updateChatAssistantDatasets(updateRagChatAssistantDatasetDTO);
            if(!commonResponse.isStatus()){
                return commonResponse;
            }
        } catch (Exception e) {
            log.error(updateRagChatAssistantDatasetDTO.getChatOutId() + "更新聊天助手关联的知识库失败", e);
            return CommonResponse.error("更新聊天助手关联的知识库失败");
        }
        return CommonResponse.success();
    }


}
