package com.sf.biz.model.dto.contract;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.vo.contract.ContractNodePageVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 合同节点分页查询DTO
 * <p>
 * 数据范围由服务端按登录人决定：
 * 管理人员（超管 / 本模块管理员）可查全部节点；
 * 普通用户仅可查「项目负责人是自己」的项目下的合同节点。
 * </p>
 */
@Schema(description = "合同节点分页查询DTO")
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class ContractNodePageQueryDTO extends Page<ContractNodePageVO> {

    /**
     * 合同ID
     */
    @Schema(description = "合同ID，非必填")
    private Long contractId;

    /**
     * 合同标的ID
     */
    @Schema(description = "合同标的ID，非必填")
    private Long contractSubjectId;

    /**
     * 项目ID
     */
    @Schema(description = "项目ID，非必填")
    private Long projectId;

    /**
     * 节点名称（模糊匹配）
     */
    @Schema(description = "节点名称，模糊匹配，非必填")
    private String nodeName;

    /**
     * 项目负责人ID
     * <p>由服务端按登录人写入，前端传值无效</p>
     */
    @Schema(hidden = true)
    private Long projectLeaderId;
}
