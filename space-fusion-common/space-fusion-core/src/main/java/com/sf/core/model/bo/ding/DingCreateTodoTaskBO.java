package com.sf.core.model.bo.ding;

import cn.hutool.core.util.ObjectUtil;
import com.sf.core.model.enums.DingCardRedirectEnum;
import com.sf.core.model.enums.DingCardTypeEnum;
import com.sf.core.model.enums.SystemCodeEnum;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.StrUtil;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
public class DingCreateTodoTaskBO {

    /**
     * 接收者的用户 unionID
     */
    private String receiverUserUnionId;

    /**
     * 业务系统侧的唯一标识ID，即业务ID。
     */
    private String sourceId;

    /**
     * 待办标题，最大长度1024。
     */
    private String subject;

    /**
     * 待办备注描述，最大长度4096。
     * 创建第三方待办时，该字段无需传入，不会正常展示。
     */
    private String description;

    /**
     * 截止时间，Unix时间戳，单位毫秒。
     */
    private Long dueTime;

    /**
     * 执行者的unionId，建议不超过100人。
     */
    private List<String> executorIds;

    /**
     * 参与者的unionId，建议不超过100人。
     */
    private List<String> participantIds;

    /**
     * APP端详情页url跳转地址，该字段长度限制为1024个字节。
     */
    private String appUrl;

    /**
     * PC端详情页url跳转地址，该字段长度限制为1024个字节。
     */
    private String pcUrl;

    /**
     * 待办内容，key和value最大长度1024。一个元素一个key和value
     */
    private List<DingCreateTodoTaskContentBO> contentList;


}
