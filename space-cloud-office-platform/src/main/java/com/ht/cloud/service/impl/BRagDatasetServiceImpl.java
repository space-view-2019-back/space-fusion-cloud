package com.ht.cloud.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.RagDatasetInitStatusEnum;
import com.ht.cloud.enums.RagDatasetViewTypeEnum;
import com.ht.cloud.forest.ragflow.client.ChatAssistantManagementClient;
import com.ht.cloud.forest.ragflow.client.DatasetManagementClient;
import com.ht.cloud.forest.ragflow.model.DatasetManagementRequest;
import com.ht.cloud.forest.ragflow.model.DatasetManagementResponse;
import com.ht.cloud.forest.ragflow.model.DocumentManagementResponse;
import com.ht.cloud.model.dto.rag.QueryRagDatasetDTO;
import com.ht.cloud.model.dto.rag.QueryRagUserViewDatasetDTO;
import com.ht.cloud.model.dto.rag.SaveRagDatasetDTO;
import com.ht.cloud.model.entity.BMeeting;
import com.ht.cloud.model.entity.BRagDataset;
import com.ht.cloud.dao.mapper.BRagDatasetMapper;
import com.ht.cloud.model.entity.RMeetingJoinUser;
import com.ht.cloud.model.entity.RRagDatasetCollaborators;
import com.ht.cloud.model.entity.RRagDatasetViewers;
import com.ht.cloud.model.entity.RRagUserChatAssistant;
import com.ht.cloud.model.entity.RRagUserChatAssistantDataset;
import com.ht.cloud.model.vo.rag.BRagDatasetPageVo;
import com.ht.cloud.service.IBRagDatasetFileService;
import com.ht.cloud.service.IBRagDatasetService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.IDCustomDictService;
import com.ht.cloud.service.IRRagDatasetCollaboratorsService;
import com.ht.cloud.service.IRRagDatasetViewersService;
import com.ht.cloud.service.IRRagUserChatAssistantDatasetService;
import com.ht.cloud.service.IRRagUserChatAssistantService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.ht.cloud.utils.CheckUserUtil;
import com.ht.cloud.utils.CompareListUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * <p>
 * 知识库主表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-05-12
 */
@Slf4j
@Service
public class BRagDatasetServiceImpl extends ServiceImpl<BRagDatasetMapper, BRagDataset> implements IBRagDatasetService {

    @Autowired
    private IRRagDatasetCollaboratorsService datasetCollaboratorsService;

    @Autowired
    private IRRagDatasetViewersService datasetViewersService;

    @Resource
    private DatasetManagementClient datasetManagementClient;

    @Autowired
    private BRagDatasetMapper ragDatasetMapper;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private IRRagUserChatAssistantService ragUserChatAssistantService;

    @Autowired
    private IRRagUserChatAssistantDatasetService ragUserChatAssistantDatasetService;

    @Autowired
    private IBRagDatasetFileService ragDatasetFileService;

    @Autowired
    private IDCustomDictService customDictService;

    @Override
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRED)
    public CommonResponse<?> save(SaveRagDatasetDTO saveRagDatasetDTO) {

        // 转换必要数据
        saveRagDatasetDTO.transData();

        // 判断是创建还是更新
        boolean isCreate = Objects.isNull(saveRagDatasetDTO.getId());

        // 检验同名
        CommonResponse<?> checkName = checkName(saveRagDatasetDTO.getName(), saveRagDatasetDTO.getId(), isCreate);
        if(!checkName.isStatus()){
            return checkName;
        }


        BRagDataset ragDatasetOld = null;
        if(!isCreate){
            // 查询知识库信息
            ragDatasetOld = this.lambdaQuery().eq(BRagDataset::getId, saveRagDatasetDTO.getId()).one();
            if(RagDatasetInitStatusEnum.UN_INIT.equals(ragDatasetOld.getInitStatus())){
                return CommonResponse.validateError("知识库未初始化，请稍后再试！");
            }
            // 校验当前用户是否可编辑
            Long loginId = SpaceFusionStpUtil.getLoginId();
            boolean commonUser = SpaceFusionStpUtil.isCommonUser();
            validEdit(ragDatasetOld, loginId, commonUser);
        }

        // 从基础服务获取用户信息映射
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        CommonResponse<Object> checkUser = checkUser(saveRagDatasetDTO, userBasicInfoVoMap);
        if (!checkUser.isStatus()) return checkUser;

        // 校验不能是默认名称
        String defaultRagFlowIdName = customDictService.getName("DEFAULT_RAG_FLOW_DATASET_OUT_ID");
        if(defaultRagFlowIdName.equals(StrUtil.trim(saveRagDatasetDTO.getName()))){
            return CommonResponse.validateError("请勿使用默认名称："+ defaultRagFlowIdName);
        }


        if(isCreate){
            addData(saveRagDatasetDTO);
        } else {
            updateData(saveRagDatasetDTO, ragDatasetOld);
        }

        return CommonResponse.success();
    }

    public void validEdit(BRagDataset ragDatasetOld, Long loginId, boolean commonUser) {
        String collaboratorIds = ragDatasetOld.getCollaboratorIds();
        List<Long> collaboratorIdList = JacksonUtil.jsonToList(collaboratorIds, Long.class);
        if(!loginId.equals(ragDatasetOld.getCreateUserId()) && !collaboratorIdList.contains(loginId) && commonUser){
            throw new InvalidParamException("您没有权限编辑该知识库！");
        }
    }

    private CommonResponse<?> checkName(String name, Long id, boolean isCreate) {
        if(StrUtil.isBlank(name)){
            return CommonResponse.validateError("知识库名称不能为空！");
        }
        if(isCreate){
            if (this.lambdaQuery().eq(BRagDataset::getName, name).count() > 0) {
                return CommonResponse.validateError("知识库名称已存在！");
            }
        } else {
            if (this.lambdaQuery().eq(BRagDataset::getName, name).ne(BRagDataset::getId, id).count() > 0) {
                return CommonResponse.validateError("知识库名称已存在！");
            }
        }
        return CommonResponse.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRED)
    public CommonResponse<?> deleteData(List<Long> ids) {
        // 先查询外部id
        List<BRagDataset> ragDatasetList = this.lambdaQuery().in(BRagDataset::getId, ids).list();
        if(CollectionUtil.isEmpty(ragDatasetList)){
            throw new InvalidParamException("删除知识库失败，请检查参数！");
        }

        // 权限
        for(BRagDataset ragDatasetOld : ragDatasetList){
            // 校验当前用户是否可编辑
            Long loginId = SpaceFusionStpUtil.getLoginId();
            boolean commonUser = SpaceFusionStpUtil.isCommonUser();
            validEdit(ragDatasetOld, loginId, commonUser);
        }

        boolean anyMatchUnInit = ragDatasetList.stream().anyMatch(ragDataset -> RagDatasetInitStatusEnum.UN_INIT.equals(ragDataset.getInitStatus()));
        if(anyMatchUnInit){
            return CommonResponse.validateError("知识库未初始化，请稍后再试！");
        }

        List<String> datasetOutIdList = ragDatasetList.stream().map(BRagDataset::getDatasetOutId).collect(Collectors.toList());

        boolean remove = this.lambdaUpdate().in(BRagDataset::getId, ids).remove();
        if(!remove){
            throw new InvalidParamException("删除知识库失败！");
        }
        // 删除关联协作人用户
        boolean removeCollaborators = datasetCollaboratorsService.lambdaUpdate().in(RRagDatasetCollaborators::getDatasetId, ids).remove();
        if(!removeCollaborators){
            throw new InvalidParamException("删除知识库关联协作人失败！");
        }
        // 删除关联查看人用户
        boolean removeViewers = datasetViewersService.lambdaUpdate().in(RRagDatasetViewers::getDatasetId, ids).remove();
        if(!removeViewers){
            throw new InvalidParamException("删除知识库关联查看人失败！");
        }
        // 删除用户关联的聊天助手对应的关联知识库 不需要了，20250520让用户聊天的时候自己勾选知识库
/*        boolean removeAssistantDataset = ragUserChatAssistantDatasetService.lambdaUpdate().in(RRagUserChatAssistantDataset::getDatasetOutId, datasetOutIdList).remove();
        if(!removeAssistantDataset){
            throw new InvalidParamException("删除用户关联的聊天助手对应的关联知识库失败！");
        }*/

        DatasetManagementRequest.DeleteDatasetsRequest request = new DatasetManagementRequest.DeleteDatasetsRequest();
        request.setIds(datasetOutIdList);
        DatasetManagementResponse datasetManagementResponse = datasetManagementClient.deleteDatasets(request);
        if (!datasetManagementResponse.isSuccess()) {
            log.error(String.format("删除知识库失败，原因:%s", datasetManagementResponse.getMessage()));
            throw new InvalidParamException(datasetManagementResponse.getErrorDescription(datasetManagementResponse.getCode()));
        }
        return CommonResponse.success();
    }

    @Override
    public CommonResponse<Page<BRagDatasetPageVo>> listPage(QueryRagDatasetDTO queryRagDatasetDTO) {
        Long loginId = SpaceFusionStpUtil.getLoginId();
        queryRagDatasetDTO.setUserId(loginId);

        boolean commonUser = SpaceFusionStpUtil.isCommonUser();
        queryRagDatasetDTO.setCommonUser(commonUser);

        Page<BRagDatasetPageVo> pageVoPage = ragDatasetMapper.listPage(queryRagDatasetDTO);
        // 遍历如果是collaboratorIds里面的用户，则有编辑权限
        List<BRagDatasetPageVo> records = pageVoPage.getRecords();
        if(CollectionUtil.isNotEmpty(records)){
            ragDatasetFileService.makeDatasetProgress(records);
            records.forEach(item -> {
                String collaboratorIds = item.getCollaboratorIds();
                List<Long> collaboratorIdList = JacksonUtil.jsonToList(collaboratorIds, Long.class);
                // 当前用户是协作人或者是管理员
                if((CollectionUtil.isNotEmpty(collaboratorIdList) && collaboratorIdList.contains(loginId)) || !commonUser){
                    item.setCanEdit(true);
                }
                // 是管理员，需要标记出那些是因为自己是管理员才看到的知识库
                if(!commonUser){
                    item.setCanEdit(true);
                    List<Long> allIds = new ArrayList<>();
                    if(RagDatasetViewTypeEnum.DEFAULT.equals(item.getViewType())) {
                        String viewerIds = item.getViewerIds();
                        List<Long> viewerIdList = JacksonUtil.jsonToList(viewerIds, Long.class);
                        allIds.addAll(viewerIdList);
                    }
                    // 合并collaboratorIdList和viewerIdList
                    allIds.addAll(collaboratorIdList);
                    if(!allIds.contains(loginId)){
                        item.setAdminShow(true);
                    }
                }
            });
        }
        return CommonResponse.success(pageVoPage);
    }

    private void updateData(SaveRagDatasetDTO saveRagDatasetDTO, BRagDataset ragDatasetOld) {

        Long loginId = SpaceFusionStpUtil.getLoginId();

        //先更新数据
        BRagDataset bRagDataset = new BRagDataset();
        bRagDataset.setId(saveRagDatasetDTO.getId());
        bRagDataset.setName(saveRagDatasetDTO.getName());
        bRagDataset.setRemark(saveRagDatasetDTO.getRemark());
        bRagDataset.setUpdateUserId(loginId);
        bRagDataset.setUpdateTime(LocalDateTime.now());
        bRagDataset.setCollaboratorIds(saveRagDatasetDTO.getCollaboratorIds());
        bRagDataset.setViewerIds(saveRagDatasetDTO.getViewerIds());
        bRagDataset.setViewType(saveRagDatasetDTO.getViewType());
        try {
            boolean update = this.lambdaUpdate().eq(BRagDataset::getId, saveRagDatasetDTO.getId()).update(bRagDataset);
            if (!update) {
                log.error("更新数据失败update是false");
                throw new InvalidParamException("更新数据失败");
            }
        } catch (DuplicateKeyException e){
            throw new InvalidParamException("知识库名已存在！");
        } catch (Exception e){
            throw new InvalidParamException("更新数据失败");
        }

        // 查出数据库协作人和查看人老数据
/*
        List<RRagDatasetCollaborators> ragDatasetCollaboratorsOldList = datasetCollaboratorsService.lambdaQuery().eq(RRagDatasetCollaborators::getDatasetId, saveRagDatasetDTO.getId()).list();
        List<RRagDatasetViewers> ragDatasetViewersOldList = datasetViewersService.lambdaQuery().eq(RRagDatasetViewers::getDatasetId, saveRagDatasetDTO.getId()).list();
*/


        // 先删除再添加
        datasetCollaboratorsService.lambdaUpdate().eq(RRagDatasetCollaborators::getDatasetId, saveRagDatasetDTO.getId()).remove();
        // 保存协作人
        saveCollaboratorIds(bRagDataset, saveRagDatasetDTO.getCollaboratorIdList());

        // 先删除再添加
        datasetViewersService.lambdaUpdate().eq(RRagDatasetViewers::getDatasetId, saveRagDatasetDTO.getId()).remove();
        // 保存查看人
        saveViewerIds(bRagDataset, saveRagDatasetDTO.getViewerIdList());

        DatasetManagementRequest.UpdateDatasetRequest updateDatasetRequest = new DatasetManagementRequest.UpdateDatasetRequest();
        updateDatasetRequest.setName(saveRagDatasetDTO.getName());
        updateDatasetRequest.setDescription(saveRagDatasetDTO.getRemark());
        DatasetManagementResponse datasetManagementResponse = datasetManagementClient.updateDataset(ragDatasetOld.getDatasetOutId(), updateDatasetRequest);
        if (!datasetManagementResponse.isSuccess()) {
            log.error(String.format("更新知识库失败，原因:%s", datasetManagementResponse.getMessage()));
            throw new InvalidParamException(datasetManagementResponse.getErrorDescription(datasetManagementResponse.getCode()));
        }

        // 处理助手关联的知识库
        // 异步处理   202505200 不再需要自动分配知识库，改为用户聊天的时候选择知识库
/*        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            processUpdateUserChatAssistantDataset(saveRagDatasetDTO, ragDatasetOld, ragDatasetCollaboratorsOldList, ragDatasetViewersOldList, loginId);
        });*/
    }

    private void processUpdateUserChatAssistantDataset(SaveRagDatasetDTO saveRagDatasetDTO, BRagDataset ragDatasetOld, List<RRagDatasetCollaborators> ragDatasetCollaboratorsOldList, List<RRagDatasetViewers> ragDatasetViewersOldList, Long loginId) {
        // 比对老数据的userId和新数据的userId，是否有变更，如果删除了则分别判断删除了哪些，如果新增了则分别判断新增了哪些
        List<Long> collaboratorIdListOld = ragDatasetCollaboratorsOldList.stream().map(RRagDatasetCollaborators::getUserId).collect(Collectors.toList());
        List<Long> viewerIdListOld = ragDatasetViewersOldList.stream().map(RRagDatasetViewers::getUserId).collect(Collectors.toList());

        List<Long> resultListOld =  new ArrayList<>();
        resultListOld.addAll(collaboratorIdListOld);
        resultListOld.addAll(viewerIdListOld);
        // 去重
        resultListOld = resultListOld.stream().distinct().collect(Collectors.toList());
        final List<Long> finalResultListOld = new ArrayList<>(resultListOld);

        List<Long> resultListNew =  new ArrayList<>();
        resultListNew.addAll(saveRagDatasetDTO.getCollaboratorIdList());
        resultListNew.addAll(saveRagDatasetDTO.getViewerIdList());
        // 去重
        resultListNew = resultListNew.stream().distinct().collect(Collectors.toList());
        final List<Long> finalResultListNew = new ArrayList<>(resultListNew);

        List<Long> addList = new ArrayList<>();
        List<Long> deleteList = new ArrayList<>();

        if(!CompareListUtil.compareLongListsIgnoreOrder(finalResultListOld, finalResultListNew)){
            // 拿到新增的数据，不处理saveRagDatasetDTO.getCollaboratorIdList()本身的数据
            List<Long> listNew = finalResultListNew.stream().filter(item -> !finalResultListOld.contains(item)).collect(Collectors.toList());
            // 拿到删除的数据，不处理saveRagDatasetDTO.getCollaboratorIdList()本身的数据
            List<Long> listDelete = finalResultListOld.stream().filter(item -> !finalResultListNew.contains(item)).collect(Collectors.toList());
            if(CollectionUtil.isNotEmpty(listNew)){
                addList.addAll(listNew);
            }
            if(CollectionUtil.isNotEmpty(listDelete)){
                deleteList.addAll(listDelete);
            }
        }

        if(CollectionUtil.isNotEmpty(addList)){
            // 去重
            addList = addList.stream().distinct().collect(Collectors.toList());
            // 处理
            addList.forEach(userId -> {
                makeChatAssistantDatasetOneUser(ragDatasetOld.getDatasetOutId(), userId, loginId);
            });
        }

        if(CollectionUtil.isNotEmpty(deleteList)){
            // 去重
            deleteList = deleteList.stream().distinct().collect(Collectors.toList());
            // 处理
            deleteList.forEach(userId -> {
                deleteChatAssistantDatasetOneUser(ragDatasetOld.getDatasetOutId(), userId, loginId);
            });
        }
    }

    public void addData(SaveRagDatasetDTO saveRagDatasetDTO){

        Long loginId = SpaceFusionStpUtil.getLoginId();

        // 先保存
        BRagDataset bRagDataset = new BRagDataset();
        bRagDataset.setName(saveRagDatasetDTO.getName());
        bRagDataset.setRemark(saveRagDatasetDTO.getRemark());
        bRagDataset.setCollaboratorIds(saveRagDatasetDTO.getCollaboratorIds());
        bRagDataset.setViewerIds(saveRagDatasetDTO.getViewerIds());
        bRagDataset.setCreateUserId(loginId);
        bRagDataset.setCreateTime(LocalDateTime.now());
        bRagDataset.setUpdateUserId(loginId);
        bRagDataset.setUpdateTime(LocalDateTime.now());
        bRagDataset.setFileNum(0);
        bRagDataset.setInitStatus(RagDatasetInitStatusEnum.INIT_COMPLETE);
        bRagDataset.setViewType(saveRagDatasetDTO.getViewType());
        // 保存
        try {
            this.save(bRagDataset);
        } catch (DuplicateKeyException e){
            throw new InvalidParamException("知识库名称已存在");
        } catch (Exception e) {
            log.error("保存知识库失败", e);
            throw new InvalidParamException("保存知识库失败");
        }

        List<Long> collaboratorIdList = saveRagDatasetDTO.getCollaboratorIdList();

        List<Long> viewerIdList = saveRagDatasetDTO.getViewerIdList();

        // 保存协作人
        saveCollaboratorIds(bRagDataset, collaboratorIdList);
        
        // 保存查看人
        saveViewerIds(bRagDataset, viewerIdList);

        // 再请求远程
        String datasetOutId = null;
        DatasetManagementRequest.CreateDatasetRequest createDatasetRequest = new DatasetManagementRequest.CreateDatasetRequest();
        createDatasetRequest.setName(saveRagDatasetDTO.getName());
        createDatasetRequest.setDescription(saveRagDatasetDTO.getRemark());
//        createDatasetRequest.setEmbedding_model("text-embedding-v4@Tongyi-Qianwen");
        createDatasetRequest.setParser_config(new DatasetManagementRequest.NaiveParserConfig());
        DatasetManagementResponse datasetManagementResponse = datasetManagementClient.createDataset(createDatasetRequest);
        if (datasetManagementResponse.isSuccess()) {
            DatasetManagementResponse.CreateDatasetResponseData datasetManagementResponseData = datasetManagementResponse.getData(DatasetManagementResponse.CreateDatasetResponseData.class);
            datasetOutId = datasetManagementResponseData.getId();
            // 更新外部id
            this.lambdaUpdate().eq(BRagDataset::getId, bRagDataset.getId()).set(BRagDataset::getDatasetOutId, datasetOutId).update();
        } else {
            log.error(String.format("创建知识库失败，原因:%s", datasetManagementResponse.getMessage()));
            throw new InvalidParamException(datasetManagementResponse.getErrorDescription(datasetManagementResponse.getCode()));
        }

        // 处理助手关联的知识库
        // 异步处理
/*        final String finalDatasetOutId = datasetOutId;
        final Long finalDatasetId  = bRagDataset.getId();
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            // 必须先上传默认文件，解析，并且解析进度100%，并且文件是有内容的！！！！！！！
            uploadDefaultFileAndCheck(finalDatasetOutId);
            // 做了uploadDefaultFileAndCheck，才能绑定给助手！！！！！！！  20250520 不绑定了，用户自己勾选知识库
//            makeChatAssistantDataset(finalDatasetOutId, collaboratorIdList, viewerIdList, loginId);

            // 更新初始化状态为已初始化
            this.lambdaUpdate().eq(BRagDataset::getId, finalDatasetId).set(BRagDataset::getInitStatus, RagDatasetInitStatusEnum.INIT_COMPLETE).update();
        });*/
    }

    private void uploadDefaultFileAndCheck(String datasetOutId) {
        // 上传默认文件
        CommonResponse<List<DocumentManagementResponse.UploadDocumentResponseData>> uploadCommonResponse = ragDatasetFileService.uploadDefaultTextFile(datasetOutId);
        if(!uploadCommonResponse.isStatus()){
            throw new InvalidParamException("上传默认文件失败！请联系管理员！");
        }
        List<DocumentManagementResponse.UploadDocumentResponseData> uploadDocumentResponseDataList = uploadCommonResponse.getInfo();
        DocumentManagementResponse.UploadDocumentResponseData uploadDocumentResponseData = uploadDocumentResponseDataList.get(0);
        String fileId = uploadDocumentResponseData.getId();
        // 上传完之后解析
        CommonResponse<?> parseResponse = ragDatasetFileService.parseDocument(datasetOutId, fileId, null);
        if(!parseResponse.isStatus()){
            throw new InvalidParamException("解析默认文件失败！请联系管理员！");
        }
        boolean isParseSuccess = false;
        while(!isParseSuccess) {
            CommonResponse<DocumentManagementResponse.ListDocumentsResponseData> listDocumentsResponseDataCommonResponse = ragDatasetFileService.listDocuments(datasetOutId, null);
            if (!listDocumentsResponseDataCommonResponse.isStatus()) {
                throw new InvalidParamException("获取默认文件列表失败！请联系管理员！");
            }
            DocumentManagementResponse.ListDocumentsResponseData listDocumentsResponseData = listDocumentsResponseDataCommonResponse.getInfo();
            List<DocumentManagementResponse.ListDocumentsResponseData.DocumentInfo> docs = listDocumentsResponseData.getDocs();
            // 从docs获取到fileId是DocumentInfo.id的一条
            if(CollectionUtil.isEmpty(docs)){
                throw new InvalidParamException("获取默认文件列表失败1！请联系管理员！");
            }
            // 必须匹配id一致的
            List<DocumentManagementResponse.ListDocumentsResponseData.DocumentInfo> documentInfoFilterList = docs.stream().filter(documentInfo -> fileId.equals(documentInfo.getId())).collect(Collectors.toList());
            DocumentManagementResponse.ListDocumentsResponseData.DocumentInfo documentInfo = documentInfoFilterList.get(0);
            // 是否成功，成功则退出循环
            Double progress = documentInfo.getProgress();
            if(progress.equals(Double.parseDouble("1.0"))){
                isParseSuccess = true;
            }
            // 把调用频率降下来
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                log.error("线程休眠异常", e);
            }
        }
    }

    private void makeChatAssistantDataset(String datasetOutId, List<Long> collaboratorIdList, List<Long> viewerIdList, Long loginId) {

        List<Long> userIdList = new ArrayList<>();

        // 处理协作人
        if(CollectionUtil.isNotEmpty(collaboratorIdList)){
            userIdList.addAll(collaboratorIdList);
        }
        // 处理查看人
        if(CollectionUtil.isNotEmpty(viewerIdList)){
            userIdList.addAll(viewerIdList);
        }

        // 最终合并处理
        // userIdList去重
        if(CollectionUtil.isNotEmpty(userIdList)){
            userIdList = userIdList.stream().distinct().collect(Collectors.toList());
            userIdList.forEach(userId -> {
                makeChatAssistantDatasetOneUser(datasetOutId, userId, loginId);
            });
        }
    }

    private void makeChatAssistantDatasetOneUser(String datasetOutId, Long userId, Long loginId) {
        RRagUserChatAssistant ragUserChatAssistant = ragUserChatAssistantService.lambdaQuery().eq(RRagUserChatAssistant::getUserId, userId).one();
        if(Objects.isNull(ragUserChatAssistant)){
            return;
        }
        List<String> datasetOutIds = new ArrayList<>();
        List<RRagUserChatAssistantDataset> rRagUserChatAssistantDatasetList = ragUserChatAssistantDatasetService.lambdaQuery().eq(RRagUserChatAssistantDataset::getChatOutId, ragUserChatAssistant.getChatOutId()).list();
        if(CollectionUtil.isNotEmpty(rRagUserChatAssistantDatasetList)){
            datasetOutIds.addAll(rRagUserChatAssistantDatasetList.stream().map(RRagUserChatAssistantDataset::getDatasetOutId).collect(Collectors.toList()));

            // 如果用户已经加过这个知识库，则直接return
            boolean anyMatchDatasetId = datasetOutIds.stream().anyMatch(datasetOutIdIn -> datasetOutIdIn.equals(datasetOutId));
            if(anyMatchDatasetId){
                log.info("用户已经加过这个知识库，则直接return");
                return;
            }
        }
        datasetOutIds.add(datasetOutId);
        // 去重
        datasetOutIds = datasetOutIds.stream().distinct().collect(Collectors.toList());
        RRagUserChatAssistantDataset rRagUserChatAssistantDataset = new RRagUserChatAssistantDataset();
        rRagUserChatAssistantDataset.setChatOutId(ragUserChatAssistant.getChatOutId());
        rRagUserChatAssistantDataset.setDatasetOutId(datasetOutId);
        rRagUserChatAssistantDataset.setCreateUserId(loginId);
        rRagUserChatAssistantDataset.setCreateTime(LocalDateTime.now());
        ragUserChatAssistantDatasetService.save(rRagUserChatAssistantDataset);
//        ragUserChatAssistantService.updateChatAssistantDatasets(ragUserChatAssistant.getChatOutId(), datasetOutIds, userId);
    }

    private void deleteChatAssistantDatasetOneUser(String datasetOutId, Long userId, Long loginId) {
        RRagUserChatAssistant ragUserChatAssistant = ragUserChatAssistantService.lambdaQuery().eq(RRagUserChatAssistant::getUserId, userId).one();
        if(Objects.isNull(ragUserChatAssistant)){
            return;
        }
        List<String> datasetOutIds = new ArrayList<>();
        List<RRagUserChatAssistantDataset> rRagUserChatAssistantDatasetList = ragUserChatAssistantDatasetService.lambdaQuery().eq(RRagUserChatAssistantDataset::getChatOutId, ragUserChatAssistant.getChatOutId()).list();
        if(CollectionUtil.isNotEmpty(rRagUserChatAssistantDatasetList)){
            datasetOutIds.addAll(rRagUserChatAssistantDatasetList.stream().map(RRagUserChatAssistantDataset::getDatasetOutId).collect(Collectors.toList()));
        }

        datasetOutIds.remove(datasetOutId);

        // 去重
        datasetOutIds = datasetOutIds.stream().distinct().collect(Collectors.toList());
        // 删除数据
        ragUserChatAssistantDatasetService.lambdaUpdate().eq(RRagUserChatAssistantDataset::getChatOutId, ragUserChatAssistant.getChatOutId()).eq(RRagUserChatAssistantDataset::getDatasetOutId, datasetOutId).remove();
        // 重新更新
//        ragUserChatAssistantService.updateChatAssistantDatasets(ragUserChatAssistant.getChatOutId(), datasetOutIds, userId);
    }

    private void saveCollaboratorIds(BRagDataset bRagDataset, List<Long> collaboratorIdList) {
        if(Objects.isNull(collaboratorIdList) || collaboratorIdList.isEmpty()){
            return;
        }
        List<RRagDatasetCollaborators> collaboratorsList = collaboratorIdList.stream().map(id -> {
            RRagDatasetCollaborators datasetCollaborators = new RRagDatasetCollaborators();
            datasetCollaborators.setUserId(id);
            datasetCollaborators.setDatasetId(bRagDataset.getId());
            return datasetCollaborators;
        }).collect(Collectors.toList());
        boolean saveBatch = datasetCollaboratorsService.saveBatch(collaboratorsList);
        if(!saveBatch){
            throw new InvalidParamException("保存协作人信息失败！");
        }
    }

    private void saveViewerIds(BRagDataset bRagDataset, List<Long> viewerIdList) {
        if(Objects.isNull(viewerIdList) || viewerIdList.isEmpty()){
            return;
        }
        List<RRagDatasetViewers> datasetViewersList = viewerIdList.stream().map(id -> {
            RRagDatasetViewers datasetViewers = new RRagDatasetViewers();
            datasetViewers.setUserId(id);
            datasetViewers.setDatasetId(bRagDataset.getId());
            return datasetViewers;
        }).collect(Collectors.toList());
        boolean saveBatch = datasetViewersService.saveBatch(datasetViewersList);
        if(!saveBatch){
            throw new InvalidParamException("保存查看人信息失败！");
        }
    }

    private CommonResponse<Object> checkUser(SaveRagDatasetDTO saveRagDatasetDTO, Map<Long, UserBasicInfoVo> userBasicInfoVoMap) {
        List<Long> collaboratorIdList = saveRagDatasetDTO.getCollaboratorIdList();
        List<Long> viewerIdList = saveRagDatasetDTO.getViewerIdList();
        if(CollectionUtil.isNotEmpty(collaboratorIdList)){
            CommonResponse<Object> exist = CheckUserUtil.checkUserExist(collaboratorIdList, userBasicInfoVoMap, "协作人");
            if (!exist.isStatus()) return exist;
        }
        if(CollectionUtil.isNotEmpty(viewerIdList)){
            CommonResponse<Object> exist = CheckUserUtil.checkUserExist(viewerIdList, userBasicInfoVoMap, "查看人");
            if (!exist.isStatus()) return exist;
        }
        return CommonResponse.success();
    }

    public void decrFileNum(Long id, Integer increment){
        int decrFileNum = ragDatasetMapper.decrFileNum(id, increment);
        if(decrFileNum <= 0){
            log.error("处理文件数量失败！");
            throw new InvalidParamException("处理文件数量失败！");
        }
    }

    @Override
    public boolean isDatasetInitialized(String datasetOutId) {
        BRagDataset ragDataset = this.lambdaQuery().eq(BRagDataset::getDatasetOutId, datasetOutId).one();
        return ragDataset != null && RagDatasetInitStatusEnum.INIT_COMPLETE.equals(ragDataset.getInitStatus());
    }

    @Override
    public List<BRagDataset> userViewDatasetList(QueryRagUserViewDatasetDTO queryDto) {
        return ragDatasetMapper.userViewDatasetList(queryDto);
    }
}
