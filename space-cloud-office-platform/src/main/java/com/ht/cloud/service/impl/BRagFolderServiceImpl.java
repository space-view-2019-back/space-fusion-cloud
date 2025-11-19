package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ht.cloud.dao.mapper.BRagDatasetFileMapper;
import com.ht.cloud.enums.RagDatasetInitStatusEnum;
import com.ht.cloud.forest.ragflow.client.DocumentManagementClient;
import com.ht.cloud.forest.ragflow.model.DocumentManagementRequest;
import com.ht.cloud.forest.ragflow.model.DocumentManagementResponse;
import com.ht.cloud.model.dto.rag.SaveRagFolderDTO;
import com.ht.cloud.model.entity.BRagDataset;
import com.ht.cloud.model.entity.BRagDatasetFile;
import com.ht.cloud.model.entity.BRagFolder;
import com.ht.cloud.dao.mapper.BRagFolderMapper;
import com.ht.cloud.service.IBRagDatasetFileService;
import com.ht.cloud.service.IBRagDatasetService;
import com.ht.cloud.service.IBRagFolderService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.utils.RagFileNameUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import com.ibm.icu.text.Collator;
import com.ibm.icu.text.RuleBasedCollator;
import com.ibm.icu.util.ULocale;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-05-29
 */
@Slf4j
@Service
public class BRagFolderServiceImpl extends ServiceImpl<BRagFolderMapper, BRagFolder> implements IBRagFolderService {

    @Autowired
    private IBRagDatasetFileService ragDatasetFileService;

    @Autowired
    private IBRagDatasetService ragDatasetService;

    @Autowired
    private BRagFolderMapper ragFolderMapper;

    @Autowired
    private BRagDatasetFileMapper ragDatasetFileMapper;

    @Autowired
    private DocumentManagementClient documentManagementClient;

    // 创建文件夹
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRED)
    public BRagFolder createFolder(SaveRagFolderDTO folder) {

        Long datasetId = folder.getDatasetId();
        BRagDataset ragDataset = ragDatasetService.lambdaQuery().eq(BRagDataset::getId, datasetId).one();
        if(Objects.isNull(ragDataset)){
            throw new InvalidParamException("知识库id获取知识库不存在");
        }

        // 验证父文件夹是否存在且属于同一数据集
        if (folder.getParentId() != 0L) {
            BRagFolder parent = ragFolderMapper.selectById(folder.getParentId());
            if (parent == null) {
                throw new InvalidParamException("父文件夹不存在");
            }
            if (!parent.getDatasetId().equals(datasetId)) {
                throw new InvalidParamException("父文件夹不属于同一数据集");
            }
        }
        BRagFolder folderSave = new BRagFolder();
        folderSave.setName(folder.getName());
        folderSave.setParentId(folder.getParentId());   // parentId是0就是根目录下的最顶级
        folderSave.setDatasetId(datasetId);
        folderSave.setCreateUserId(SpaceFusionStpUtil.getLoginId());
        folderSave.setCreateTime(LocalDateTime.now());
        folderSave.setUpdateUserId(SpaceFusionStpUtil.getLoginId());
        folderSave.setUpdateTime(LocalDateTime.now());
        int insert = ragFolderMapper.insert(folderSave);
        if (insert != 1) {
            throw new InvalidParamException("创建文件夹失败");
        }
        return folderSave;
    }

    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRED)
    public void deleteFolder(Long datasetId, Long folderId) {
        // 根目录是虚拟的，不可删除
        if (folderId == 0L) {
            throw new InvalidParamException("根目录不可删除");
        }

        BRagFolder ragFolder = this.lambdaQuery().eq(BRagFolder::getId, folderId).one();
        if (ragFolder == null) {
            throw new InvalidParamException("文件夹不存在");
        }
        if (!ragFolder.getDatasetId().equals(datasetId)) {
            throw new InvalidParamException("文件夹不属于当前数据集");
        }

        BRagDataset ragDataset = ragDatasetService.lambdaQuery().eq(BRagDataset::getId, datasetId).one();
        if (ragDataset == null) {
            throw new InvalidParamException("数据集不存在");
        }
        if (ragDataset.getInitStatus() != RagDatasetInitStatusEnum.INIT_COMPLETE) {
            throw new InvalidParamException("数据集未初始化完成");
        }

        // 校验是否能编辑
        Long loginId = SpaceFusionStpUtil.getLoginId();
        boolean commonUser = SpaceFusionStpUtil.isCommonUser();
        ragDatasetService.validEdit(ragDataset, loginId, commonUser);

        // 1. 获取所有子文件夹ID（包括自身）
        List<Long> folderIds = getSubFolderIds(folderId);
        if (CollectionUtil.isEmpty(folderIds)) {
            throw new InvalidParamException("文件夹不存在，当前为删除文件夹功能，必须要有一个文件夹!");
        }

        // 2. 获取所有关联文件的外部ID
        List<String> fileOutIds = ragDatasetFileMapper.getFileOutIdsByFolderIds(folderIds);

        // 3. 删除所有关联文件
        if(CollectionUtil.isNotEmpty(fileOutIds)) {
            int deleteByFolderIds = ragDatasetFileMapper.deleteByFolderIds(folderIds);
            if (deleteByFolderIds != fileOutIds.size()) {
                throw new InvalidParamException("删除关联文件失败");
            }
        }

        // 4. 删除所有文件夹
        int deleteByIds = ragFolderMapper.deleteByIds(folderIds);
        if (deleteByIds != folderIds.size()) {
            throw new InvalidParamException("删除文件夹失败");
        }

        // 减少数据集文件计数
        try {
            // 文件数减去记录数
            ragDatasetService.decrFileNum(datasetId, -fileOutIds.size());
            log.info("减少数据集[{}]文件数成功: {}", datasetId, fileOutIds.size());
        } catch (Exception e) {
            log.error("减少数据集文件数量失败", e);
            throw new InvalidParamException("减少数据集文件数量失败");
        }

        // 异步删除远程文件
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            fileOutIds.forEach(fileOutId -> {
                // 构建删除文档请求
                DocumentManagementRequest.DeleteDocumentsRequest request = new DocumentManagementRequest.DeleteDocumentsRequest();
                request.setIds(Arrays.asList(fileOutId));
                DocumentManagementResponse response = documentManagementClient.deleteDocuments(ragDataset.getDatasetOutId(), request);
                // 如果删除失败则返回错误
                if (!response.isSuccess()) {
                    log.error("删除远程文档失败: {}", response);
                    log.error("删除远程文档失败: {}", response.getMessage());
                }
            });
        });
    }

    // 获取所有子文件夹ID（BFS实现）
    private List<Long> getSubFolderIds(Long folderId) {
        List<Long> allIds = new ArrayList<>();
        Queue<Long> queue = new LinkedList<>();
        queue.offer(folderId);

        while (!queue.isEmpty()) {
            Long currentId = queue.poll();
            allIds.add(currentId);

            List<Long> childrenIds = ragFolderMapper.selectChildrenIds(currentId);
            if (childrenIds != null && !childrenIds.isEmpty()) {
                queue.addAll(childrenIds);
            }
        }
        return allIds;
    }



    // 移动文件夹
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRED)
    public void moveFolder(Long folderId, Long newParentId) {

        // 检查两个id不能一样
        if (folderId.equals(newParentId)) {
            throw new InvalidParamException("不能将文件夹移动到自己本身");
        }

        // 检查新父文件夹是否有效
        if (newParentId != 0L) {
            BRagFolder folder = ragFolderMapper.selectById(folderId);
            if (folder == null) throw new InvalidParamException("文件夹不存在");

            BRagFolder newParent = ragFolderMapper.selectById(newParentId);
            if (newParent == null) throw new InvalidParamException("目标文件夹不存在");

            if (!newParent.getDatasetId().equals(folder.getDatasetId())) {
                throw new InvalidParamException("目标文件夹不属于同一数据集");
            }

            // 防止循环引用
            if (isDescendant(newParentId, folderId)) {
                throw new InvalidParamException("不能将文件夹移动到自己的子文件夹中");
            }
        }

        // 更新父文件夹
        BRagFolder update = new BRagFolder();
        update.setId(folderId);
        update.setParentId(newParentId);
        update.setUpdateTime(LocalDateTime.now());
        update.setUpdateUserId(SpaceFusionStpUtil.getLoginId());
        int updated = ragFolderMapper.updateById(update);
        if (updated != 1) {
            throw new InvalidParamException("移动文件夹失败");
        }
    }


    // 检查是否后代文件夹
    private boolean isDescendant(Long parentId, Long checkId) {
        if (parentId == null) return false;

        Set<Long> visited = new HashSet<>();
        Queue<Long> queue = new LinkedList<>();
        queue.offer(parentId);

        while (!queue.isEmpty()) {
            Long currentId = queue.poll();
            if (currentId.equals(checkId)) return true;

            if (!visited.contains(currentId)) {
                visited.add(currentId);
                List<Long> children = ragFolderMapper.selectChildrenIds(currentId);
                if (children != null && !children.isEmpty()) {
                    queue.addAll(children);
                }
            }
        }
        return false;
    }

    // 构建文件夹树
    public List<BRagFolder> getFolderTree(Long datasetId) {

        BRagDataset ragDataset = ragDatasetService.lambdaQuery().eq(BRagDataset::getId, datasetId).one();
        if (ragDataset == null) {
            throw new InvalidParamException("数据集不存在");
        }

        // 获取该数据集下所有文件夹
        List<BRagFolder> allFolders = ragFolderMapper.selectList(
                new QueryWrapper<BRagFolder>().eq("dataset_id", datasetId));

        // 获取该数据集下所有文件
        List<BRagDatasetFile> ragDatasetFileList = ragDatasetFileService.lambdaQuery().eq(BRagDatasetFile::getDatasetId, datasetId).list();

        // 处理掉前缀
        ragDatasetFileList = ragDatasetFileList.stream().map(ragDatasetFile -> ragDatasetFile.setFileName(RagFileNameUtil.removeFirstBracketPair(ragDatasetFile.getFileName()))).collect(Collectors.toList());

        // 按文件夹ID分组文件
        Map<Long, List<BRagDatasetFile>> filesByFolder = ragDatasetFileList.stream()
                .collect(Collectors.groupingBy(BRagDatasetFile::getFolderId));

        // 构建树形结构
        // 中文自然排序（数字感知）比较器：在循环外创建并复用
        Collator collator = Collator.getInstance(new ULocale("zh_CN"));
        if (collator instanceof RuleBasedCollator) {
            ((RuleBasedCollator) collator).setNumericCollation(true);
        }
        Map<Long, BRagFolder> folderMap = new HashMap<>();
        for (BRagFolder folder : allFolders) {
            folder.setChildren(new ArrayList<>());
            List<BRagDatasetFile> files = filesByFolder.getOrDefault(folder.getId(), Collections.emptyList());
            // 暂时只计算当前文件夹的文件进度（后面会计算包含子文件夹的总进度）
            BigDecimal currentProgress = ragDatasetFileService.calcProgressMain(files);
            // 文件按自然顺序（中文+数字感知）排序
            files.sort((a, b) -> collator.compare(a.getFileName(), b.getFileName()));
            // 赋值
            folder.setFiles(files);
            folder.setProgress(currentProgress);
            folderMap.put(folder.getId(), folder);
        }

        // 构建父子关系
        for (BRagFolder folder : allFolders) {
            if (folder.getParentId() != 0L) {
                BRagFolder parent = folderMap.get(folder.getParentId());
                if (parent != null) {
                    parent.getChildren().add(folder);
                }
            }
        }

        // 构建根节点
        BRagFolder rootNode = new BRagFolder();
        rootNode.setId(0L);
        rootNode.setName("根目录");
        // 根目录下的文件
        List<BRagDatasetFile> rootFiles = new ArrayList<>();
        if (filesByFolder.containsKey(0L)) {
            rootFiles.addAll(filesByFolder.get(0L));
        }
        // 根目录文件按自然顺序（中文+数字感知）排序
        rootFiles.sort((a, b) -> collator.compare(a.getFileName(), b.getFileName()));
        rootNode.setFiles(rootFiles);
        // 计算根目录的文件进度（后面会计算包含子文件夹的总进度）
        BigDecimal rootProgress = ragDatasetFileService.calcProgressMain(rootFiles);
        rootNode.setProgress(rootProgress);
        // 根目录下的一级文件夹
        List<BRagFolder> rootChildren = allFolders.stream()
                .filter(f -> f.getParentId() == 0L)
                .collect(Collectors.toList());
        rootNode.setChildren(rootChildren);

        // 递归计算包含所有子文件夹的总进度
        calculateTotalProgress(rootNode);

        // 返回只包含根节点的列表
        return Collections.singletonList(rootNode);
    }

    /**
     * 递归计算文件夹的总进度（包含所有子文件夹的进度）
     * 使用后序遍历：从最底层的叶子节点开始，一层一层向上计算
     * 进度值在0-1之间，通过计算平均值来确保不超过1
     * 注意：完全空的文件夹（既无文件也无子文件夹）被视为100%完成
     * @param folder 文件夹
     * @return 总进度（平均值）
     */
    private BigDecimal calculateTotalProgress(BRagFolder folder) {
        // 当前文件夹内文件的平均进度（已经在第302行计算好了）
        BigDecimal currentProgress = folder.getProgress() != null ? folder.getProgress() : BigDecimal.ZERO;
        
        // 判断文件夹是否有文件
        List<BRagDatasetFile> files = folder.getFiles();
        boolean hasFiles = files != null && !files.isEmpty();
        
        // 判断文件夹是否有子文件夹
        List<BRagFolder> children = folder.getChildren();
        boolean hasChildren = children != null && !children.isEmpty();
        
        // 如果文件夹既没有文件也没有子文件夹（完全空），视为100%完成
        if (!hasFiles && !hasChildren) {
            folder.setProgress(BigDecimal.ONE);
            return BigDecimal.ONE;
        }
        
        // 后序遍历：先递归处理所有子节点（从叶子节点开始向上计算）
        if (hasChildren) {
            List<BigDecimal> allProgresses = new ArrayList<>();
            
            // 先递归计算所有子文件夹的进度（从最底层叶子节点开始）
            for (BRagFolder child : children) {
                // 递归调用：会先处理子节点的所有子节点，直到叶子节点
                BigDecimal childProgress = calculateTotalProgress(child);
                if (childProgress != null) {
                    // 子节点的进度已经包含了其所有子节点的总进度
                    allProgresses.add(childProgress);
                }
            }
            
            // 只有当当前文件夹有文件时，才添加文件进度到平均值计算
            // 这样可以避免空文件夹的0%进度拉低整体进度
            if (hasFiles) {
                allProgresses.add(currentProgress);
            }
            
            // 计算平均值（当前文件夹的文件进度（如果有）+ 所有子文件夹的总进度）
            if (!allProgresses.isEmpty()) {
                BigDecimal sum = allProgresses.stream()
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                currentProgress = sum.divide(
                        BigDecimal.valueOf(allProgresses.size()), 
                        4, 
                        RoundingMode.HALF_UP
                );
            }
        }
        // 如果没有子文件夹但有文件，直接使用文件进度（currentProgress已经在上面计算好了）
        
        // 更新当前文件夹的进度为总进度（平均值）
        folder.setProgress(currentProgress);
        return currentProgress;
    }
}
