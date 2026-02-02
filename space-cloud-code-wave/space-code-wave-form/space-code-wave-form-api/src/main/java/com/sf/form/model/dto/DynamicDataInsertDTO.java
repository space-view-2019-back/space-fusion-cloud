package com.sf.form.model.dto;

import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.form.model.dto.process.ApplyProcessNodeDTO;
import com.sf.form.model.enums.WaveFormDataSourceEnum;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 动态数据插入DTO
 * 用于提交表单数据，包含主表和子表的数据信息
 *
 * @author CodeWave
 * @since 2024-01-01
 */
@Data
@Accessors(chain = true)
public class DynamicDataInsertDTO {

    /**
     * 主表数据
     */
    private Map<String, Object> mainData;

    /**
     * 子表数据列表
     * Key: 子表名称
     * Value: 子表数据列表
     */
    private Map<String, List<Map<String, Object>>> subDataList;

    /**
     * 操作人ID
     */
    private Long operatorId;

    /**
     * 操作人名称
     */
    private String operatorName;


    /**
     * 钉钉流程节点配置列表（启动审批流程时使用）
     * 用于指定审批流程的节点配置，所有节点都在同一层级
     * 当提供此配置时，系统会根据配置启动对应的审批流程
     */
    private List<DingTalkProcessNodeSubmitDTO> processNodeConfigList;

    /**
     * 自定义流程ID（非必填）
     * 用于指定自定义流程ID，当提供此配置时，系统生成的流程id为此id
     */
    private Long customProcessId;

    /**
     * 自定义mainId（非必填）
     * 用于指定自定义主表id，当提供此配置时，系统生成的主表id为此id
     */
    private Long customMainId;

    /**
     * 数据来源
     */
    private WaveFormDataSourceEnum dataSource;

    // （审批参数）编辑的时候必填，新增的时候非必填
    private ApplyProcessNodeDTO applyProcessNodeDTO;

    /**
     * 校验审批参数
     */
    public void validateApplyProcessNodeDTO() {
        if(Objects.isNull(applyProcessNodeDTO)){
            throw new InvalidParamException("审批参数不能为空");
        }
        // 校验里面的参数
        EntityValidateUtil.valid(applyProcessNodeDTO);
    }
} 