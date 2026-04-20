package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.constant.SystemConfigInfo;
import com.ht.cloud.enums.RagFileAccessApplyAccessTypeEnum;
import com.ht.cloud.enums.RagFileAccessApplyStatusEnum;
import com.ht.cloud.model.dto.rag.BRagDatasetFileAccessApplyCardDataDTO;
import com.ht.cloud.model.dto.rag.BRagDatasetFileAccessApplyFileCardDataDTO;
import com.ht.cloud.model.dto.rag.QueryBRagDatasetFileAccessApplyDTO;
import com.ht.cloud.model.dto.rag.RagDatasetFileAccessApplyDTO;
import com.ht.cloud.model.dto.rag.remoteProcess.RagFileProcessCallbackDTO;
import com.ht.cloud.model.entity.BRagDatasetFile;
import com.ht.cloud.model.entity.BRagDatasetFileAccessApply;
import com.ht.cloud.dao.mapper.BRagDatasetFileAccessApplyMapper;
import com.ht.cloud.model.entity.BRagDataset;
import com.ht.cloud.model.entity.BRagDatasetFileAccessApplyDetail;
import com.ht.cloud.model.entity.BRagDatasetFileAccessApplyUser;
import com.ht.cloud.model.vo.rag.BRagDatasetFileAccessApplyFileVo;
import com.ht.cloud.model.vo.rag.BRagDatasetFileAccessApplyVo;
import com.ht.cloud.service.IBProcessService;
import com.ht.cloud.service.IBRagDatasetFileAccessApplyDetailService;
import com.ht.cloud.service.IBRagDatasetFileAccessApplyService;
import com.ht.cloud.service.IBRagDatasetFileAccessApplyUserService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.IBRagDatasetFileService;
import com.ht.cloud.service.IBRagDatasetService;
import com.ht.cloud.service.IDCustomDictService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.ht.cloud.utils.RagFileNameUtil;
import com.sf.core.constant.SfRocketMQGlobalConstant;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.ding.DingCardNotifyBO;
import com.sf.core.model.bo.process.SubmitProcessBO;
import com.sf.core.model.enums.DingCardRedirectEnum;
import com.sf.core.model.enums.SystemCodeEnum;
import com.sf.core.model.vo.process.SfProcessNodeVo;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import com.sf.mq.service.IRocketMQService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import java.time.LocalDateTime;

/**
 * <p>
 * 知识库文件可访问性审批记录表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2026-04-09
 */
@Slf4j
@Service
public class BRagDatasetFileAccessApplyServiceImpl extends ServiceImpl<BRagDatasetFileAccessApplyMapper, BRagDatasetFileAccessApply> implements IBRagDatasetFileAccessApplyService {

    @Autowired
    private IBRagDatasetFileService ragDatasetFileService;

    @Autowired
    private IBRagDatasetService ragDatasetService;

    @Autowired
    private IBRagDatasetFileAccessApplyDetailService ragDatasetFileAccessApplyDetailService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private IBProcessService processService;

    @Autowired
    private IBRagDatasetFileAccessApplyUserService ragDatasetFileAccessApplyUserService;

    @Autowired
    private IDCustomDictService customDictService;

    @Autowired
    private IRocketMQService rocketMQService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> startProcess(RagDatasetFileAccessApplyDTO dto) {
        /**
         * 先查询文件信息，是否存在，还有是否都在同一个知识库
         */
        List<BRagDatasetFile> bRagDatasetFiles = ragDatasetFileService.listByIds(dto.getFileIdList());
        if(CollectionUtil.isEmpty(bRagDatasetFiles)){
            throw new InvalidParamException("文件不存在！");
        }
        if(bRagDatasetFiles.size() != dto.getFileIdList().size()){
            throw new InvalidParamException("存在勾选的文件不存在，请刷新！");
        }
        if(bRagDatasetFiles.stream().map(BRagDatasetFile::getDatasetId).distinct().count() != 1){
            throw new InvalidParamException("存在文件不在同一个知识库，请确认！");
        }
        if(bRagDatasetFiles.stream().anyMatch(bRagDatasetFile -> !bRagDatasetFile.getDatasetId().equals(dto.getDatasetId()))){
            throw new InvalidParamException("存在文件不在同一个知识库，请确认！2");
        }
        // 手动校验流程DTO
        // 校验流程中节点的处理人id是否重复
        dto.getNodeVos().forEach(nodeVo -> {
            List<UserBasicInfoVo> handleInfos = nodeVo.getHandleInfos();
            // 检验handleInfos的id是否重复
            if(CollectionUtil.isNotEmpty(handleInfos)){
                List<Long> handleInfoIds = handleInfos.stream().map(UserBasicInfoVo::getId).collect(Collectors.toList());
                if(handleInfoIds.size() != handleInfoIds.stream().distinct().count()){
                    throw new InvalidParamException("流程节点处理人id不能重复！");
                }
            }
        });



        // 保存访问审批记录
        BRagDatasetFileAccessApply bRagDatasetFileAccessApply = new BRagDatasetFileAccessApply();
        bRagDatasetFileAccessApply.setUserId(dto.getLoginId());
        List<Long> fileIdList = dto.getFileIdList();
        String fileIds = null;
        if (CollectionUtil.isNotEmpty(fileIdList)) {
            // 转换成String List
            fileIds = JacksonUtil.toJsonString(fileIdList.stream()
                    .map(String::valueOf)
                    .collect(Collectors.toList()));
        } else {
            fileIds = JacksonUtil.toJsonString(new ArrayList<>());
        }
        bRagDatasetFileAccessApply.setFileIds(fileIds);
        bRagDatasetFileAccessApply.setDatasetId(dto.getDatasetId());
        bRagDatasetFileAccessApply.setApplyStatus(RagFileAccessApplyStatusEnum.APPROVE_ING);
        bRagDatasetFileAccessApply.setAccessType(RagFileAccessApplyAccessTypeEnum.DOWNLOAD);
        bRagDatasetFileAccessApply.setApplyReason(dto.getApplyReason());
        bRagDatasetFileAccessApply.setCreateUserId(dto.getLoginId());
        bRagDatasetFileAccessApply.setCreateTime(LocalDateTimeUtil.now());
        try {
            boolean save = save(bRagDatasetFileAccessApply);
            if(!save){
                throw new InvalidParamException("保存失败！");
            }
        } catch (DuplicateKeyException e) {
            throw new InvalidParamException("保存失败，请勿重复提交！");
        } catch (DataIntegrityViolationException e) {
            throw new InvalidParamException("保存失败，请勿重复提交！2");
        } catch (Exception e) {
            throw new InvalidParamException("保存失败！");
        }
        String ragFileCanDownloadTimes = customDictService.getValue("RAG_FILE_CAN_DOWNLOAD_TIMES");
        if(StrUtil.isBlank(ragFileCanDownloadTimes)){
            throw new InvalidParamException("请先配置RAG_FILE_CAN_DOWNLOAD_TIMES！");
        }
        // 转成Long
        Long canDownloadTimes = Long.parseLong(ragFileCanDownloadTimes);
        // 明细
        List<BRagDatasetFileAccessApplyDetail> bRagDatasetFileAccessApplyDetailList = new ArrayList<>();
        fileIdList.forEach(fileId -> {
            BRagDatasetFileAccessApplyDetail bRagDatasetFileAccessApplyDetail = new BRagDatasetFileAccessApplyDetail();
            bRagDatasetFileAccessApplyDetail.setAccessApplyId(bRagDatasetFileAccessApply.getId());
            bRagDatasetFileAccessApplyDetail.setFileId(fileId);
            bRagDatasetFileAccessApplyDetail.setAccessCount(0L);
            bRagDatasetFileAccessApplyDetail.setRemainingAttempts(canDownloadTimes);
            bRagDatasetFileAccessApplyDetailList.add(bRagDatasetFileAccessApplyDetail);
        });
        try {
            boolean saveBatch = ragDatasetFileAccessApplyDetailService.saveBatch(bRagDatasetFileAccessApplyDetailList);
            if(!saveBatch){
                throw new InvalidParamException("批量保存失败！");
            }
        } catch (DuplicateKeyException e) {
            throw new InvalidParamException("批量保存失败，请勿重复提交！");
        } catch (DataIntegrityViolationException e) {
            throw new InvalidParamException("批量保存失败，请勿重复提交！2");
        } catch (Exception e) {
            throw new InvalidParamException("批量保存失败！");
        }
        // 处理掉前缀
        bRagDatasetFiles = bRagDatasetFiles.stream().map(ragDatasetFile -> ragDatasetFile.setFileName(RagFileNameUtil.removeFirstBracketPair(ragDatasetFile.getFileName()))).collect(Collectors.toList());
        generateCallBack(bRagDatasetFileAccessApply,  bRagDatasetFiles, dto.getNodeVos(), dto.getLoginId());
        return CommonResponse.success();
    }

    @Override
    public CommonResponse<?> applyCallBack(RagFileProcessCallbackDTO dto, RagFileAccessApplyStatusEnum ragFileAccessApplyStatusEnum) {
        log.info("applyCallBack:{}", dto);
        BRagDatasetFileAccessApply ragDatasetFileAccessApply = getById(dto.getAccessApplyId());
        if(ragDatasetFileAccessApply == null){
            log.info("申请不存在！applyCallBack:{}", dto);
            throw new InvalidParamException("申请不存在！");
        }
        ragDatasetFileAccessApply.setApplyStatus(ragFileAccessApplyStatusEnum);
        if(RagFileAccessApplyStatusEnum.APPROVE_PASS.equals(ragFileAccessApplyStatusEnum)){
            // 一周有效
            ragDatasetFileAccessApply.setAccessStartTime(LocalDateTimeUtil.now());
            ragDatasetFileAccessApply.setAccessEndTime(LocalDateTimeUtil.now().plusDays(7));
        }
        updateById(ragDatasetFileAccessApply);
        if(RagFileAccessApplyStatusEnum.APPROVE_PASS.equals(ragFileAccessApplyStatusEnum)){
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                sendNotifyCard(ragDatasetFileAccessApply);
            });
        }
        return CommonResponse.success();
    }

    public void generateCallBack(BRagDatasetFileAccessApply ragDatasetFileAccessApply, List<BRagDatasetFile> bRagDatasetFiles, List<SfProcessNodeVo> nodeVos, Long loginId) {
        Integer TEMPLATE_GROUP_TYPE = 7;
        SubmitProcessBO submitProcessBO = new SubmitProcessBO(TEMPLATE_GROUP_TYPE, 1, nodeVos);
        // 手机所有文件的文件名，组成list
        List<String> fileNameList = bRagDatasetFiles.stream().map(BRagDatasetFile::getFileName).collect(Collectors.toList());
        Map<String, String> cardInfoMap = getCardMap(ragDatasetFileAccessApply, fileNameList);

        submitProcessBO.setDataId(ragDatasetFileAccessApply.getId());

        BRagDatasetFileAccessApplyCardDataDTO ragDatasetFileAccessApplyCardDataDTO = BRagDatasetFileAccessApplyCardDataDTO.convertFromEntity(ragDatasetFileAccessApply);
        List<BRagDatasetFileAccessApplyFileCardDataDTO> fileList = new ArrayList<>();
        bRagDatasetFiles.forEach(bRagDatasetFile -> {
            BRagDatasetFileAccessApplyFileCardDataDTO fileCardDataDTO = new BRagDatasetFileAccessApplyFileCardDataDTO();
            fileCardDataDTO.setAccessApplyId(ragDatasetFileAccessApply.getId());
            fileCardDataDTO.setFileId(bRagDatasetFile.getId());
            fileCardDataDTO.setFileName(bRagDatasetFile.getFileName());
            fileList.add(fileCardDataDTO);
        });
        ragDatasetFileAccessApplyCardDataDTO.setFileList(fileList);

        // 详情内容放进去
        submitProcessBO.setCacheData(JacksonUtil.toJsonString(ragDatasetFileAccessApplyCardDataDTO));
        submitProcessBO.setCardInfoMap(cardInfoMap);
        submitProcessBO.setSuccessCallbackUrl(SystemConfigInfo.instance.getApplicationName() + "/ragDatasetFileAccessApply/applyCallBackComplete");
        submitProcessBO.setFailCallbackUrl(SystemConfigInfo.instance.getApplicationName() + "/ragDatasetFileAccessApply/applyCallBackReject");
        submitProcessBO.setCancelCallbackUrl(SystemConfigInfo.instance.getApplicationName() + "/ragDatasetFileAccessApply/applyCallBackCancel");
        RagFileProcessCallbackDTO processCallbackDTO = new RagFileProcessCallbackDTO();
        processCallbackDTO.setAccessApplyId(ragDatasetFileAccessApply.getId());
        submitProcessBO.setCallbackData(JacksonUtil.toJsonString(processCallbackDTO));

        // 校对
        Optional<SfProcessNodeVo> submitNode = nodeVos.stream().filter(item -> Integer.valueOf(1).equals(item.getSequence())).findFirst();
        List<UserBasicInfoVo> submitNodeHandleInfos = submitNode.get().getHandleInfos();
        UserBasicInfoVo submitNodeFirstUser = submitNodeHandleInfos.getFirst();
        submitProcessBO.setLoginId(submitNodeFirstUser.getId());


        // 审批或签
        // 先获取当前登录用户允许的审批人列表
        List<Long> allowedApprovalUserIds = getAllowedApprovalUserIds(loginId);
        if(CollectionUtil.isEmpty(allowedApprovalUserIds)){
            throw new InvalidParamException("校验可选择审批人为空，请联系知识库管理员，配置部门相关审批人！");
        }

        Optional<SfProcessNodeVo> applyNode = nodeVos.stream().filter(item -> Integer.valueOf(2).equals(item.getSequence())).findFirst();
        List<UserBasicInfoVo> applyNodeHandleInfos = applyNode.get().getHandleInfos();
        List<Long> applyNodeHandleInfosUserIdList = applyNodeHandleInfos.stream().map(applyNodeHandleInfo -> applyNodeHandleInfo.getId()).toList();
        if(CollectionUtil.isEmpty(applyNodeHandleInfosUserIdList)){
            throw new InvalidParamException("请选择审批人！");
        }

        // 校验审批人是否在允许的审批人列表中
        Set<Long> allowedUserIdSet = new HashSet<>(allowedApprovalUserIds);
        for (Long handleUserId : applyNodeHandleInfosUserIdList) {
            if (!allowedUserIdSet.contains(handleUserId)) {
                throw new InvalidParamException("审批人不在允许的审批人列表中，请确认！");
            }
        }


        Map<String, List<Long>> applyKeyUserMaps = new HashMap<>();
        applyKeyUserMaps.put("rag_file_apply", applyNodeHandleInfosUserIdList);

        // 所有参数放进去
        submitProcessBO.setUserMaps(applyKeyUserMaps);


//        JacksonUtil.toJsonString(submitProcessBO);
        //后面要记录每次请求结果
        CommonResponse<Long> response =  processService.submitProcess(submitProcessBO);
        if(!response.isStatus()){
            log.error("流程提交失败，请检查流程模板配置，message："+response.getMsg());
            throw new InvalidParamException("流程提交失败："+response.getMsg());
        } else {
            this.lambdaUpdate()
                    .eq(BRagDatasetFileAccessApply::getId, ragDatasetFileAccessApply.getId())
                    .set(BRagDatasetFileAccessApply::getProcessId, response.getInfo())
                    .update();
        }
    }

    private Map<String, String> getCardMap(BRagDatasetFileAccessApply ragDatasetFileAccessApply, List<String> fileNameList){
        Map<String, String> cardInfoMap = new HashMap<>();
        cardInfoMap.put("apply_reason", ragDatasetFileAccessApply.getApplyReason());
        cardInfoMap.put("file_names", String.join(",", fileNameList));
        cardInfoMap.put("apply_time", LocalDateTimeUtil.formatNormal(ragDatasetFileAccessApply.getCreateTime()));
        cardInfoMap.put("apply_by", spaceFusionBasicFeignService.userBasicMap().getInfo().get(ragDatasetFileAccessApply.getCreateUserId()).getNickname());
        return cardInfoMap;
    }

    @Override
    public Page<BRagDatasetFileAccessApplyVo> getListPage(QueryBRagDatasetFileAccessApplyDTO query) {
        Page<BRagDatasetFileAccessApply> page = lambdaQuery()
                .eq(ObjectUtil.isNotNull(query.getId()), BRagDatasetFileAccessApply::getId, query.getId())
                .eq(ObjectUtil.isNotNull(query.getUserId()), BRagDatasetFileAccessApply::getUserId, query.getUserId())
                .eq(ObjectUtil.isNotNull(query.getApplyStatus()), BRagDatasetFileAccessApply::getApplyStatus, RagFileAccessApplyStatusEnum.getByCode(query.getApplyStatus()))
                .eq(ObjectUtil.isNotNull(query.getDatasetId()), BRagDatasetFileAccessApply::getDatasetId, query.getDatasetId())
                .orderByDesc(BRagDatasetFileAccessApply::getCreateTime)
                .page(new Page<>(query.getCurrent(), query.getSize()));

        // 转换为VO
        Page<BRagDatasetFileAccessApplyVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        List<BRagDatasetFileAccessApplyVo> voList = page.getRecords().stream()
                .map(BRagDatasetFileAccessApplyVo::convertFromEntity)
                .collect(Collectors.toList());

        // 批量查询文件详情列表并填充到VO
        if (CollectionUtil.isNotEmpty(voList)) {
            // 获取所有datasetId并查询知识库名称
            List<Long> datasetIds = voList.stream()
                    .map(BRagDatasetFileAccessApplyVo::getDatasetId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());
            Map<Long, String> datasetNameMap = new HashMap<>();
            if (CollectionUtil.isNotEmpty(datasetIds)) {
                List<BRagDataset> datasets = ragDatasetService.listByIds(datasetIds);
                datasetNameMap.putAll(datasets.stream()
                        .collect(Collectors.toMap(BRagDataset::getId, BRagDataset::getName)));
            }

            List<Long> applyIds = voList.stream().map(BRagDatasetFileAccessApplyVo::getId).collect(Collectors.toList());
            List<BRagDatasetFileAccessApplyFileVo> allFileDetails = baseMapper.selectFileDetailListByApplyIds(applyIds);
            // 处理掉前缀
            allFileDetails = allFileDetails.stream().map(ragDatasetFile -> ragDatasetFile.setFileName(RagFileNameUtil.removeFirstBracketPair(ragDatasetFile.getFileName()))).collect(Collectors.toList());
            // 按accessApplyId分组转成Map
            Map<Long, List<BRagDatasetFileAccessApplyFileVo>> fileDetailMap = allFileDetails.stream()
                    .collect(Collectors.groupingBy(BRagDatasetFileAccessApplyFileVo::getAccessApplyId));
            // 填充到每个VO
            voList.forEach(vo -> {
                vo.setFileList(fileDetailMap.getOrDefault(vo.getId(), new ArrayList<>()));
                vo.setDatasetName(datasetNameMap.get(vo.getDatasetId()));
            });
        }

        voPage.setRecords(voList);
        return voPage;
    }

    @Override
    public boolean checkDownloadAccess(Long userId, Long fileId, LocalDateTime checkTime) {
        if (userId == null || fileId == null) {
            return false;
        }

        LocalDateTime effectiveTime = checkTime != null ? checkTime : LocalDateTimeUtil.now();

        // 查询该用户所有已通过的审批记录
        List<BRagDatasetFileAccessApply> approvedApplies = lambdaQuery()
                .eq(BRagDatasetFileAccessApply::getUserId, userId)
                .eq(BRagDatasetFileAccessApply::getApplyStatus, RagFileAccessApplyStatusEnum.APPROVE_PASS)
                .le(BRagDatasetFileAccessApply::getAccessStartTime, effectiveTime)
                .ge(BRagDatasetFileAccessApply::getAccessEndTime, effectiveTime)
                .list();

        if (CollectionUtil.isEmpty(approvedApplies)) {
            log.info("用户{}没有针对文件{}的有效审批记录", userId, fileId);
            return false;
        }

        // 检查是否有审批记录包含该文件
        for (BRagDatasetFileAccessApply apply : approvedApplies) {
            List<Long> fileIds = JacksonUtil.jsonToList(apply.getFileIds(), Long.class);
            if (CollectionUtil.isNotEmpty(fileIds) && fileIds.contains(fileId)) {
                return true;
            }
        }

        return false;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean checkAndDecrementDownloadCount(Long userId, Long fileId, Long accessApplyId) {
        if (userId == null || fileId == null) {
            return false;
        }

        LocalDateTime now = LocalDateTimeUtil.now();

        // 查询该用户所有已通过且有效的审批记录
        BRagDatasetFileAccessApply approvedApply = lambdaQuery()
                .eq(BRagDatasetFileAccessApply::getId, accessApplyId)
                .eq(BRagDatasetFileAccessApply::getUserId, userId)
                .eq(BRagDatasetFileAccessApply::getApplyStatus, RagFileAccessApplyStatusEnum.APPROVE_PASS)
                .le(BRagDatasetFileAccessApply::getAccessStartTime, now)
                .ge(BRagDatasetFileAccessApply::getAccessEndTime, now)
                .one();

        if (Objects.isNull(approvedApply)) {
            log.info("用户{}没有针对文件{}的有效审批记录", userId, fileId);
            return false;
        }

        // 找到包含该文件的审批记录
        List<Long> fileIds = JacksonUtil.jsonToList(approvedApply.getFileIds(), Long.class);
        if (CollectionUtil.isNotEmpty(fileIds) && fileIds.contains(fileId)) {
            // 扣减下载次数
            boolean decremented = ragDatasetFileAccessApplyDetailService.decrementRemainingAttempts(approvedApply.getId(), fileId);
            if (decremented) {
                log.info("用户{}下载文件{}次数扣减成功", userId, fileId);
                return true;
            } else {
                log.warn("用户{}下载文件{}次数扣减失败，可能次数不足", userId, fileId);
                return false;
            }
        }


        return false;
    }

    @Override
    public List<Long> getAllowedApprovalUserIds(Long userId) {
        if (userId == null) {
            return new ArrayList<>();
        }

        // 1. 获取用户对应的所有部门ID
        List<Long> userDeptIds = new ArrayList<>();
        userDeptIds.add(userId);
        CommonResponse<Map<Long, List<Long>>> deptListMapResponse = spaceFusionBasicFeignService.getUserDeptListMap(userDeptIds);
        if (deptListMapResponse == null || !deptListMapResponse.isStatus() || deptListMapResponse.getInfo() == null) {
            log.error("知识库审批-获取用户部门列表失败，userId: {}", userId);
            throw new InvalidParamException("获取知识库审批人时获取用户部门列表失败，请联系管理员");
        }

        List<Long> deptIds = deptListMapResponse.getInfo().get(userId);
        if (CollectionUtil.isEmpty(deptIds)) {
            log.error("知识库审批-用户没有所属部门，userId: {}", userId);
            return new ArrayList<>();
        }

        // 2. 根据部门ID查询 b_rag_dataset_file_access_apply_user 表
        List<BRagDatasetFileAccessApplyUser> applyUsers = ragDatasetFileAccessApplyUserService.lambdaQuery()
                .in(BRagDatasetFileAccessApplyUser::getDeptId, deptIds)
                .list();

        if (CollectionUtil.isEmpty(applyUsers)) {
            log.error("知识库审批-部门没有配置审批人，deptIds: {}", deptIds);
            return new ArrayList<>();
        }

        // 3. 合并所有 userIds 并去重
        Set<Long> userIdSet = new HashSet<>();
        for (BRagDatasetFileAccessApplyUser applyUser : applyUsers) {
            String userIdsJson = applyUser.getUserIds();
            if (userIdsJson != null && !userIdsJson.isEmpty()) {
                List<Long> userIds = JacksonUtil.jsonToList(userIdsJson, Long.class);
                if (CollectionUtil.isNotEmpty(userIds)) {
                    userIdSet.addAll(userIds);
                }
            }
        }

        return new ArrayList<>(userIdSet);
    }

    /**
     * 文件访问审批-发送钉钉卡片通知
     */
    public boolean sendNotifyCard(BRagDatasetFileAccessApply ragDatasetFileAccessApply) {
        try {
            Long userId = ragDatasetFileAccessApply.getUserId();
            // 构造钉钉消息内容
            String content = null;
            content = String.format("星云智库文件下载审批通过，申请理由：《%s》，点击当前卡片去下载吧！具体路径：星联融合平台->星云办公平台->星云智库->审批列表", ragDatasetFileAccessApply.getApplyReason());

            // 这里假设DingTalkUtil有发送卡片消息的方法，实际可根据你们的实现调整
            // 例如：DingTalkUtil.sendCardMessage(title, content, dingIdList, dingDingExamNotifyId);
            log.info("文件访问审批-发送钉钉考试卡片通知 content={}, userId={}", content, userId);

            DingCardNotifyBO dingCardNotifyBO =  DingCardNotifyBO.makeNotify(SystemCodeEnum.RAG_FILE_ACCESS_APPROVE, content, Arrays.asList(userId),ragDatasetFileAccessApply.getId(), DingCardRedirectEnum.RAG_FILE_ACCESS_APPROVE);
            rocketMQService.syncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG,dingCardNotifyBO);
            return true;
        } catch (Exception e) {
            log.error("文件访问审批-发送钉钉卡片通知失败", e);
            return false;
        }
    }
}
