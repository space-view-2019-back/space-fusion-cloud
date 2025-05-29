package com.ht.cloud.controller;


import com.ht.cloud.model.dto.rag.SaveRagFolderDTO;
import com.ht.cloud.model.entity.BRagFolder;
import com.ht.cloud.service.IBRagFolderService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 知识库数据集文件夹管理控制器
 * @author Claude
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "知识库数据集文件夹管理控制器", satellite = false)
@RequestMapping("/ragDatasetFolderFile")
public class RagDatasetFolderController {


    @Autowired
    private IBRagFolderService ragFolderService;


    /**
     * 创建文件夹
     * @param folder
     * @return
     */
    @SatPermission(apiDesc = "创建文件夹", satellite = false)
    @PostMapping("/create")
    public CommonResponse<BRagFolder> createFolder(@RequestBody @Valid SaveRagFolderDTO folder) {
        BRagFolder ragFolder = ragFolderService.createFolder(folder);
        return CommonResponse.success(ragFolder);
    }

    /**
     * 删除文件夹
     * @param datasetId 内部知识库id
     * @param folderId
     * @return
     */
    @SatPermission(apiDesc = "删除文件夹", satellite = false)
    @PostMapping("/delete")
    public CommonResponse<Void> deleteFolder(@RequestParam Long datasetId, @RequestParam Long folderId) {
        ragFolderService.deleteFolder(datasetId, folderId);
        return CommonResponse.success();
    }


    /**
     * 重命名文件夹
     * @param folderId
     * @param newName
     * @return
     */
    @SatPermission(apiDesc = "重命名文件夹", satellite = false)
    @PostMapping("/rename")
    public CommonResponse<BRagFolder> renameFolder(@RequestParam Long folderId,
                                      @RequestParam String newName) {
        BRagFolder folder = ragFolderService.getById(folderId);
        if (folder == null) {
            throw new InvalidParamException("文件夹不存在");
        }
        folder.setName(newName);
        folder.setUpdateTime(LocalDateTime.now());
        folder.setUpdateUserId(SpaceFusionStpUtil.getLoginId());
        ragFolderService.updateById(folder);
        return CommonResponse.success(folder);
    }


    /**
     * 移动文件夹
     * @param folderId
     * @param newParentId
     * @return
     */
    @SatPermission(apiDesc = "移动文件夹", satellite = false)
    @PostMapping("/move")
    public CommonResponse<Void> moveFolder(@RequestParam Long folderId,
                              @RequestParam(required = false) Long newParentId) {
        ragFolderService.moveFolder(folderId, newParentId);
        return CommonResponse.success();
    }


    /**
     * 获取文件夹树
     * @param datasetId
     * @return
     */
    @SatPermission(apiDesc = "获取文件夹树", satellite = false)
    @PostMapping("/tree")
    public CommonResponse<List<BRagFolder>> getFolderTree(@RequestParam Long datasetId) {
        return CommonResponse.success(ragFolderService.getFolderTree(datasetId));
    }

}
