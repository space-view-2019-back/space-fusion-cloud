package com.sf.biz.model.dto.ding;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.BaseDTO;
import com.sf.biz.model.entity.BContracts;
import com.sf.biz.model.entity.BDingProcessInstances;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 合同节点关联钉钉实例
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DingProcessDTO  extends Page<BDingProcessInstances> {


    /**
     * 钉钉流程类型
     */
    @NotBlank(message = "钉钉流程类型")
    private  String  processType;

    /**
     * 合同节点ID
     */
    @NotNull(message = "合同节点ID")
    private  Long  contractNodeId;

}
