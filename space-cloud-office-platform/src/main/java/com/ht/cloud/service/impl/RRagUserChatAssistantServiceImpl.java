package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.ht.cloud.enums.RagDatasetInitStatusEnum;
import com.ht.cloud.model.dto.rag.UpdateRagChatAssistantDatasetDTO;
import com.ht.cloud.model.entity.BRagDataset;
import com.ht.cloud.model.entity.RRagUserChatAssistant;
import com.ht.cloud.dao.mapper.RRagUserChatAssistantMapper;
import com.ht.cloud.service.IBRagDatasetService;
import com.ht.cloud.service.IDCustomDictService;
import com.ht.cloud.service.IRRagUserChatAssistantService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.forest.ragflow.client.ChatAssistantManagementClient;
import com.ht.cloud.forest.ragflow.model.ChatAssistantManagementRequest;
import com.ht.cloud.forest.ragflow.model.ChatAssistantManagementResponse;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-05-13
 */
@Slf4j
@Service
public class RRagUserChatAssistantServiceImpl extends ServiceImpl<RRagUserChatAssistantMapper, RRagUserChatAssistant> implements IRRagUserChatAssistantService {

    @Autowired
    private ChatAssistantManagementClient chatAssistantManagementClient;

    @Autowired
    private IBRagDatasetService ragDatasetService;

    @Autowired
    private IDCustomDictService dictService;
    
    /**
     * 创建聊天助手
     * @param name 聊天助手名称
     * @param datasetOutIds 关联的数据集外部ID列表
     * @param userId 用户ID
     * @return 创建结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> createChatAssistant(String name, List<String> datasetOutIds, Long userId) {

        // 判断是否已经存在
        RRagUserChatAssistant ragUserChatAssistant = this.lambdaQuery().eq(RRagUserChatAssistant::getUserId, userId).one();
        if(Objects.nonNull(ragUserChatAssistant)){
            log.error("用户已经创建过聊天助手了, name:{}, userId: {}", name, userId);
            return CommonResponse.error(name + "已经创建过聊天助手了!");
        }

        String ragChatAssistantModel = dictService.getValue("RAG_CHAT_ASSISTANT_MODEL");
        if(StrUtil.isBlank(ragChatAssistantModel)){
            // 使用r1
            ragChatAssistantModel = "deepseek-r1";
        }

        // 创建基本请求
        ChatAssistantManagementRequest.CreateChatAssistantRequest request = new ChatAssistantManagementRequest.CreateChatAssistantRequest();
        request.setName(name);
        request.setDataset_ids(datasetOutIds);
        ChatAssistantManagementRequest.LLMConfig llmConfig = new ChatAssistantManagementRequest.LLMConfig();
//        llmConfig.setModel_name(ragChatAssistantModel);
        request.setLlm(llmConfig);
        ChatAssistantManagementRequest.PromptConfig promptConfig = new ChatAssistantManagementRequest.PromptConfig();
        ChatAssistantManagementRequest.Variable variable = new ChatAssistantManagementRequest.Variable();
        variable.setKey("knowledge");
        variable.setOptional(false);
        List<ChatAssistantManagementRequest.Variable> variables = new ArrayList<>();
        variables.add(variable);
        promptConfig.setVariables(variables);
        request.setPrompt(promptConfig);
        
        // 调用高级版本的创建方法
        return createChatAssistant(request, userId);
    }
    
    /**
     * 创建聊天助手（高级版本）
     * @param request 创建聊天助手请求
     * @param userId 用户ID
     * @return 创建结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> createChatAssistant(ChatAssistantManagementRequest.CreateChatAssistantRequest request, Long userId) {
        try {
            // 参数校验
            if (request == null) {
                return CommonResponse.error("请求参数不能为空");
            }
            
            if (request.getName() == null || request.getName().trim().isEmpty()) {
                return CommonResponse.error("聊天助手名称不能为空");
            }
            
            // 首先创建本地数据库记录
            RRagUserChatAssistant chatAssistant = new RRagUserChatAssistant();
            chatAssistant.setUserId(userId);
            chatAssistant.setCreateUserId(userId);
            chatAssistant.setCreateTime(LocalDateTime.now());
            chatAssistant.setUpdateUserId(userId);
            chatAssistant.setUpdateTime(LocalDateTime.now());
            chatAssistant.setChatOutName(request.getName());
            
            // 保存记录到数据库，此时chatOutId还是空的
            boolean saveResult = save(chatAssistant);
            if (!saveResult) {
                log.error("保存聊天助手记录失败, userId: {}, name: {}", userId, request.getName());
                return CommonResponse.error("保存聊天助手记录失败");
            }

            // 调用远程API创建聊天助手
            log.info("调用RagFlow API创建聊天助手, userId: {}, name: {}", userId, request.getName());
            ChatAssistantManagementResponse response = chatAssistantManagementClient.createChatAssistant(request);
            
            // 检查远程调用是否成功
            if (!response.isSuccess()) {
                log.error("RagFlow创建聊天助手失败, userId: {}, name: {}, error: {}", 
                        userId, request.getName(), response.getMessage());
               throw new InvalidParamException("创建远程聊天助手失败: " + response.getMessage());
            }
            
            // 从响应中获取外部聊天助手ID
            ChatAssistantManagementResponse.CreateChatAssistantResponseData data = 
                    response.getData(ChatAssistantManagementResponse.CreateChatAssistantResponseData.class);
            
            if (data == null || data.getId() == null) {
                log.error("RagFlow创建聊天助手成功但未返回ID, userId: {}, name: {}", userId, request.getName());
               throw new InvalidParamException("创建远程聊天助手成功但未返回ID");
            }
            
            String chatOutId = data.getId();
            log.info("成功创建远程聊天助手, userId: {}, chatOutId: {}", userId, chatOutId);
            
            // 更新本地数据库记录，设置外部聊天助手ID
            chatAssistant.setChatOutId(chatOutId);
            boolean updateResult = updateById(chatAssistant);
            
            if (!updateResult) {
                log.error("更新聊天助手外部ID失败, userId: {}, chatOutId: {}", userId, chatOutId);
               throw new InvalidParamException("更新聊天助手外部ID失败");
            }
            
            return CommonResponse.success(chatAssistant);
        } catch (Exception e) {
            log.error("创建聊天助手失败", e);
           throw new InvalidParamException("创建聊天助手失败: " + e.getMessage());
        }
    }

    /**
     * 更新聊天助手关联的知识库
     * @return 更新结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> updateChatAssistantDatasets(UpdateRagChatAssistantDatasetDTO updateRagChatAssistantDatasetDTO) {
        String chatOutId = updateRagChatAssistantDatasetDTO.getChatOutId();
        List<String> datasetOutIds = updateRagChatAssistantDatasetDTO.getDatasetOutIds();
        String defaultRagFlowId = dictService.getValue("DEFAULT_RAG_FLOW_DATASET_OUT_ID");
        try {
            if(CollectionUtil.isNotEmpty(datasetOutIds)) {
                // 排除默认知识库，如果前端穿了默认知识库id，则返回错误
                if (datasetOutIds.contains(defaultRagFlowId)) {
                    return CommonResponse.error("系统内置默认知识库不能直接关联，请联系管理员！");
                }

                // 根据datasetOutIds查出知识库
                List<BRagDataset> ragDatasetList = ragDatasetService.lambdaQuery().in(BRagDataset::getDatasetOutId, datasetOutIds).list();
                List<String> datasetOutOldIds = ragDatasetList.stream().map(BRagDataset::getDatasetOutId).collect(Collectors.toList());
                // 如果有知识库不存在，则返回对应知识库名称提示知识库不存在请联系管理员
                if (datasetOutIds.size() != datasetOutOldIds.size()) {
                    List<String> notExistDatasetOutIds = datasetOutIds.stream()
                            .filter(datasetOutId -> !datasetOutOldIds.contains(datasetOutId))
                            .collect(Collectors.toList());
                    return CommonResponse.error("知识库不存在：" + notExistDatasetOutIds + "，请刷新页面");
                }
                // 如果有知识库未初始化，则返回对应知识库名称提示未初始化
                if (ragDatasetList.stream().anyMatch(dataset -> dataset.getInitStatus() != RagDatasetInitStatusEnum.INIT_COMPLETE)) {
                    List<String> notInitDatasetNames = ragDatasetList.stream()
                            .filter(dataset -> dataset.getInitStatus() != RagDatasetInitStatusEnum.INIT_COMPLETE)
                            .map(BRagDataset::getName)
                            .collect(Collectors.toList());
                    return CommonResponse.error("知识库未初始化：" + notInitDatasetNames);
                }
            }
            
            // 参数校验
            if (chatOutId == null || chatOutId.trim().isEmpty()) {
                return CommonResponse.error("聊天助手ID不能为空");
            }

            if(CollectionUtil.isNotEmpty(datasetOutIds)){
                // 查询聊天助手是否存在
                LambdaQueryWrapper<RRagUserChatAssistant> wrapper = new LambdaQueryWrapper<>();
                wrapper.eq(RRagUserChatAssistant::getChatOutId, chatOutId);
                RRagUserChatAssistant chatAssistant = getOne(wrapper);

                if (chatAssistant == null) {
                    log.error("聊天助手不存在, chatOutId: {}", chatOutId);
                    return CommonResponse.error("聊天助手不存在");
                }
            }

/*            if (datasetOutIds == null) {
                datasetOutIds = new ArrayList<>();
            }*/

            // 如果都不勾选则默认添加一个默认的datasetOutId，默认知识库
            if(CollectionUtil.isEmpty(datasetOutIds)){
                datasetOutIds = new ArrayList<>();
                datasetOutIds.add(defaultRagFlowId);
            }

            // 创建更新请求对象，只设置dataset_ids，保留原名称
            ChatAssistantManagementRequest.UpdateChatAssistantRequest request = new ChatAssistantManagementRequest.UpdateChatAssistantRequest();
            request.setDataset_ids(datasetOutIds);
            
            // 调用远程API更新聊天助手
            log.info("调用RagFlow API更新聊天助手知识库, chatOutId: {}, datasetOutIds: {}", chatOutId, datasetOutIds);
            ChatAssistantManagementResponse response = chatAssistantManagementClient.updateChatAssistant(chatOutId, request);
            
            // 检查远程调用是否成功 code=102 就是知识库没有解析完成的文件
            if (!response.isSuccess()) {
                log.error("RagFlow更新聊天助手知识库失败, chatOutId: {}, code: {} , error: {}",
                        chatOutId, response.getCode() ,response.getMessage());
                return CommonResponse.error("code："+ response.getCode() +"，更新聊天助手知识库失败，请刷新界面或者检查知识库是否存在已解析完成的文件: " + response.getMessage());
            }
            
            // 更新本地数据库记录时间戳
/*            chatAssistant.setUpdateUserId(userId);
            chatAssistant.setUpdateTime(LocalDateTime.now());
            boolean updateResult = updateById(chatAssistant);
            
            if (!updateResult) {
                log.error("更新聊天助手记录失败, chatOutId: {}", chatOutId);
               throw new InvalidParamException("更新聊天助手记录失败");
            }*/
            
            return CommonResponse.success();
        } catch (Exception e) {
            log.error("更新聊天助手知识库失败", e);
           throw new InvalidParamException("更新聊天助手知识库失败");
        }
    }
    
    /**
     * 获取聊天助手列表
     * @param queryParams 查询参数Map，支持 page, page_size, orderby, desc, id, name 等参数
     * @return 聊天助手列表
     */
    @Override
    public CommonResponse<List<ChatAssistantManagementResponse.ListChatAssistantsResponseData>> listChatAssistants(Map<String, Object> queryParams) {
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
                queryParams.put("page_size", 10);
            }
            
            // 调用RagFlow API获取聊天助手列表
            log.info("调用RagFlow API获取聊天助手列表, 参数: {}", queryParams);
            ChatAssistantManagementResponse response = chatAssistantManagementClient.listChatAssistants(queryParams);
            
            // 检查远程调用是否成功
            if (!response.isSuccess()) {
                log.error("RagFlow获取聊天助手列表失败, error: {}", response.getMessage());
                return CommonResponse.error("获取聊天助手列表失败: " + response.getMessage());
            }
            
            // 直接获取助手信息
            List<ChatAssistantManagementResponse.ListChatAssistantsResponseData> assistantData =
                    response.getDataList(ChatAssistantManagementResponse.ListChatAssistantsResponseData.class);
            
            if (assistantData == null) {
                log.warn("RagFlow获取聊天助手列表成功但数据为空");
                return CommonResponse.success(new ArrayList<ChatAssistantManagementResponse.ListChatAssistantsResponseData>());
            }
            
            log.info("成功获取聊天助手信息");
            return CommonResponse.success(assistantData);
        } catch (Exception e) {
            log.error("获取聊天助手列表失败", e);
            return CommonResponse.error("获取聊天助手列表失败: " + e.getMessage());
        }
    }

    @Override
    public CommonResponse<?> updateAllAssistantsModel() {
        // 查出所有助手
        // 参数转换为Map
        Map<String, Object> queryParams = new HashMap<>();
        queryParams.put("page", 1);
        queryParams.put("page_size", 100000);
        CommonResponse<List<ChatAssistantManagementResponse.ListChatAssistantsResponseData>> listCommonResponse = this.listChatAssistants(queryParams);
        List<ChatAssistantManagementResponse.ListChatAssistantsResponseData> listCommonResponseInfoList = listCommonResponse.getInfo();
        List<String> errorMessages = new ArrayList<>();
        String ragChatAssistantModel = dictService.getValue("RAG_CHAT_ASSISTANT_MODEL");
        if(StrUtil.isBlank(ragChatAssistantModel)){
            return CommonResponse.error("请先在字典配置聊天助手模型");
        }
        if(CollectionUtil.isNotEmpty(listCommonResponseInfoList)){
            listCommonResponseInfoList.forEach(item -> {
                ChatAssistantManagementRequest.UpdateChatAssistantRequest request = new ChatAssistantManagementRequest.UpdateChatAssistantRequest();
                ChatAssistantManagementRequest.LLMConfig llmConfig = new ChatAssistantManagementRequest.LLMConfig();
                llmConfig.setModel_name(ragChatAssistantModel);
                request.setLlm(llmConfig);
                request.setName(item.getName());
                request.setLlm(llmConfig);
                ChatAssistantManagementRequest.PromptConfig promptConfig = new ChatAssistantManagementRequest.PromptConfig();
                ChatAssistantManagementRequest.Variable variable = new ChatAssistantManagementRequest.Variable();
                variable.setKey("knowledge");
                variable.setOptional(false);
                List<ChatAssistantManagementRequest.Variable> variables = new ArrayList<>();
                variables.add(variable);
                promptConfig.setVariables(variables);
                request.setPrompt(promptConfig);
                ChatAssistantManagementResponse chatAssistantManagementResponse = chatAssistantManagementClient.updateChatAssistant(item.getId(), request);
                // 收集更新失败信息
                if(!chatAssistantManagementResponse.isSuccess()){
                    String msg = String.format("更新助手失败, 助手ID: %s, 错误信息: %s", item.getId(), chatAssistantManagementResponse.getMessage());
                    errorMessages.add(msg);
                    log.error(msg);
                }
            });
        }
        if(CollectionUtil.isNotEmpty(errorMessages)){
            // 判断是部分还是全部错误
            String msgPrefix = errorMessages.size() != listCommonResponseInfoList.size() ? "部分助手更新失败" : "全部助手更新失败";
            return CommonResponse.error(msgPrefix + String.join("\n", errorMessages));
        }
        return CommonResponse.success();
    }
}
