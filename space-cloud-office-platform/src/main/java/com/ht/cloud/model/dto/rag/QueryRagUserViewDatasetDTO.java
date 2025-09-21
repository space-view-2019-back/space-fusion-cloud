package com.ht.cloud.model.dto.rag;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.vo.rag.BRagDatasetPageVo;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QueryRagUserViewDatasetDTO {

    /**
     * 用户id
     */
    private Long userId;


    /**
     * 外部数据集ID List
     */
    private List<String> datasetOutIdList;
}
