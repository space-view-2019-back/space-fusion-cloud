package com.ht.cloud.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.forest.ragflow.model.ChatAssistantManagementResponse;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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

    /**
     * 获取聊天助手列表
     * 
     * @param page 页码
     * @param pageSize 每页数量
     * @param orderby 排序字段
     * @param desc 是否降序
     * @param id 聊天助手ID筛选
     * @param name 聊天助手名称筛选
     * @return 聊天助手列表
     */
    @SatPermission(apiDesc = "获取聊天助手列表", satellite = false)
    @PostMapping("/listChatAssistants")
    public CommonResponse<List<ChatAssistantManagementResponse.ListChatAssistantsResponseData>> listChatAssistants(
            @RequestParam(value = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(value = "pageSize", required = false, defaultValue = "20") Integer pageSize,
            @RequestParam(value = "orderby", required = false) String orderby,
            @RequestParam(value = "desc", required = false) Boolean desc,
            @RequestParam(value = "id", required = false) String id,
            @RequestParam(value = "name", required = false) String name) {
        try {
            // 参数转换为Map
            Map<String, Object> queryParams = new HashMap<>();
            queryParams.put("page", page);
            queryParams.put("page_size", pageSize);
            
            if (orderby != null) {
                queryParams.put("orderby", orderby);
            }
            
            if (desc != null) {
                queryParams.put("desc", desc);
            }
            
            if (id != null && !id.isEmpty()) {
                queryParams.put("id", id);
            }
            
            if (name != null && !name.isEmpty()) {
                queryParams.put("name", name);
            }
            
            // 调用服务
            return ragUserChatAssistantService.listChatAssistants(queryParams);
        } catch (Exception e) {
            log.error("获取聊天助手列表失败", e);
            return CommonResponse.error("获取聊天助手列表失败: " + e.getMessage());
        }
    }
    
    /**
     * 获取聊天助手列表（高级查询）
     * 
     * @param queryParams 查询参数Map
     * @return 聊天助手列表
     */
    @SatPermission(apiDesc = "获取聊天助手列表（高级查询）", satellite = false)
    @PostMapping("/listChatAssistantsAdvanced")
    public CommonResponse<List<ChatAssistantManagementResponse.ListChatAssistantsResponseData>> listChatAssistantsAdvanced(
            @RequestBody(required = false) Map<String, Object> queryParams) {
        try {
            // 参数为空时初始化
            if (queryParams == null) {
                queryParams = new HashMap<>();
            }
            
            // 设置默认参数
            if (!queryParams.containsKey("page")) {
                queryParams.put("page", 1);
            }
            
            if (!queryParams.containsKey("page_size")) {
                queryParams.put("page_size", 20);
            }
            
            // 参数名称转换（如果需要）
            if (queryParams.containsKey("pageSize")) {
                queryParams.put("page_size", queryParams.remove("pageSize"));
            }
            
            // 调用服务
            return ragUserChatAssistantService.listChatAssistants(queryParams);
        } catch (Exception e) {
            log.error("获取聊天助手列表（高级查询）失败", e);
            return CommonResponse.error("获取聊天助手列表失败: " + e.getMessage());
        }
    }

    /**
     * 一键更新模型
     */
    @SatPermission(apiDesc = "一键更新模型", satellite = false)
    @PostMapping("/updateAllAssistantsModel")
    public CommonResponse<?> updateAllAssistantsModel() {
        try {
            return ragUserChatAssistantService.updateAllAssistantsModel();
        } catch (Exception e) {
            log.error("一键更新模型失败", e);
            return CommonResponse.error("一键更新模型失败");
        }
    }
}
