package com.ht.cloud.model.dto.ins;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.enums.InstructionTypeEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class SaveInsDTO extends QuerySatelliteDTO {

    /**
     * id 雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 参数code
     */
    @NotNull(message = "指令代号必填")
    private String code;

    /**
     * 参数name
     */
    @NotNull(message = "指令名称必填")
    private String name;

    /**
     * 指令类型 1-直接指令 2-间接指令 3-程控指令块 4-程控数据块 ,参考：InstructionTypeEnum
     */
    @NotNull(message = "指令类型必填")
    private InstructionTypeEnum type;

    /**
     * 指令内容
     */
    @NotBlank(message = "指令内容必填")
    private String content;

    /**
     * 指令类型
     */
    private String category;

    /**
     * 分组ID
     */
    @NotNull(message = "指令分组ID必填")
    private Long groupId;


    /**
     * 参数code
     */
    private String fileCode;

    /**
     * 校对人
     */
    @NotNull
    private Long verifyId;

}
