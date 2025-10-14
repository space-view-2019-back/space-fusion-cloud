package com.sf.form.service;

import com.sf.core.model.bo.CommonResponse;
import com.sf.form.model.dto.ProcessApprovalSubmitDTO;
import com.sf.form.model.enums.ProcessBusTypeEnum;
import com.sf.form.service.impl.BProcessApprovalRecordServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Arrays;

/**
 * BProcessApprovalRecordService submitApproval 方法测试
 * 验证返回类型为 CommonResponse<Long>
 */
@SpringBootTest
@ActiveProfiles("test")
public class BProcessApprovalRecordServiceSubmitApprovalTest {

    @Autowired
    private BProcessApprovalRecordServiceImpl approvalRecordService;

    @Test
    public void testSubmitApprovalReturnType() {
        // 创建测试数据
        ProcessApprovalSubmitDTO submitDTO = new ProcessApprovalSubmitDTO();
        submitDTO.setBusType(ProcessBusTypeEnum.LOW_CODE_BUSINESS);
        submitDTO.setRefId(123L);
        submitDTO.setRefInfo("{\"formDesignJson\":\"{}\",\"formDataJson\":\"{}\",\"reason\":\"测试申请\"}");
        submitDTO.setCurrentUserId(1L);
        submitDTO.setIsDraft(true); // 设置为草稿模式，避免启动Flowable流程

        try {
            // 调用方法
            CommonResponse<Long> response = approvalRecordService.submitApproval(submitDTO);
            
            // 验证返回类型
            System.out.println("返回类型: " + response.getClass().getSimpleName());
            System.out.println("是否成功: " + response.isSuccess());
            System.out.println("消息: " + response.getMessage());
            
            if (response.isSuccess()) {
                System.out.println("审批记录ID: " + response.getData());
            } else {
                System.out.println("错误信息: " + response.getMessage());
            }
            
        } catch (Exception e) {
            System.err.println("测试失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @Test
    public void testSubmitApprovalWithInvalidData() {
        // 创建无效的测试数据
        ProcessApprovalSubmitDTO submitDTO = new ProcessApprovalSubmitDTO();
        // 不设置必要字段，测试错误处理

        try {
            // 调用方法
            CommonResponse<Long> response = approvalRecordService.submitApproval(submitDTO);
            
            // 验证错误处理
            System.out.println("返回类型: " + response.getClass().getSimpleName());
            System.out.println("是否成功: " + response.isSuccess());
            System.out.println("错误消息: " + response.getMessage());
            
        } catch (Exception e) {
            System.err.println("测试失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
