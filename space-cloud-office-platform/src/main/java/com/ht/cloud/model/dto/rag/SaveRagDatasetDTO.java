package com.ht.cloud.model.dto.rag;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.enums.RagDatasetViewTypeEnum;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * <p>
 * 知识库主表
 * </p>
 *
 * @author Wh
 * @since 2025-05-12
 */
@Data
@NoArgsConstructor
public class SaveRagDatasetDTO {


    /**
     * ID
     */
    private Long id;

    /**
     * 知识库名称
     */
    @NotBlank(message = "知识库名称必填")
    @Size(max = 30, message = "知识库名称不能超过30个字符")
    private String name;

    /**
     * 备注
     */
    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;

    /**
     * 协作人idList
     */
    @NotEmpty(message = "协作人不能为空")
    @Size(min = 1, message = "至少需要一个协作人")
    private List<Long> collaboratorIdList;

    /**
     * 查看人idList
     */
    private List<Long> viewerIdList;

    /**
     * 查看权限类型
     */
    @NotNull(message = "查看权限类型必传")
    private RagDatasetViewTypeEnum viewType;

    /**
     * 协作人ids，不需要传
     */
    private String collaboratorIds;

    /**
     * 查看人ids，不需要传
     */
    private String viewerIds;

    // 转换数据方法
    public void transData(){
        collaboratorIds = null;
        viewerIds = null;
        if(CollectionUtil.isNotEmpty(collaboratorIdList)){
            // 转换成String List
            collaboratorIds = JacksonUtil.toJsonString(collaboratorIdList.stream().map(String::valueOf).collect(Collectors.toList()));
        } else {
            collaboratorIds = JacksonUtil.toJsonString(new ArrayList<>());
        }

        if(CollectionUtil.isNotEmpty(viewerIdList)){
            // 转换成String List
            viewerIds = JacksonUtil.toJsonString(viewerIdList.stream().map(String::valueOf).collect(Collectors.toList()));
        } else {
            viewerIds = JacksonUtil.toJsonString(new ArrayList<>());
        }
    }
}
