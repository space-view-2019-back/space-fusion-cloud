package com.ht.cloud.config.valid;


import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.ht.cloud.model.dto.plan.SavePlanDto;
import com.ht.cloud.model.enums.PlanTypeEnum;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * PlanDto 的自定义校验器实现类
 */
public class PlanValidator implements ConstraintValidator<ValidPlan, SavePlanDto> {

    @Override
    public boolean isValid(SavePlanDto dto, ConstraintValidatorContext context) {
        if (dto == null
                || dto.getPlanType() == null
                || StrUtil.isBlank(dto.getPlanContent())) {
            return true;
        }

        boolean isValid = true;
        context.disableDefaultConstraintViolation();
        PlanTypeEnum type = dto.getPlanType();

        switch (type) {
            case CONTRACT -> isValid &= validateContract(dto, context);
            case MONTHLY -> isValid &= validateMonthly(dto, context);
            case ANNUAL -> isValid &= validateAnnual(dto, context,false);
            case AEROSPACE -> isValid &= validateAerospace(dto, context);
            case DEPARTMENT -> isValid &= validateDepartment(dto, context);
        }

        // 公共校验：时间先后
        if (dto.getStartDate() != null && dto.getEndDate() != null && dto.getStartDate().isAfter(dto.getEndDate())) {
            addConstraintViolation(context, "计划结束时间不能早于开始时间", "endDate");
            isValid = false;
        }

        return isValid;
    }

    private boolean validateContract(SavePlanDto dto, ConstraintValidatorContext context) {
        boolean valid = true;
        if (ObjectUtil.isNull(dto.getModelId())) {
            addConstraintViolation(context, "所属型号不能为空", "modelId");
            valid = false;
        }
        if (StrUtil.isBlank(dto.getCompletionFormat())) {
            addConstraintViolation(context, "完成形式不能为空", "completionFormat");
            valid = false;
        }
        return valid;
    }

    private boolean validateMonthly(SavePlanDto dto, ConstraintValidatorContext context) {
//        boolean valid = true;
//        if (ObjectUtil.isNull(dto.getParentId())) {
//            addConstraintViolation(context, "必须关联一个年度节点，父节点ID不能为空", "parentId");
//            valid = false;
//        }
//        return valid & validateAnnual(dto, context); // 月度计划继承年度计划部分字段
        return  validateAnnual(dto, context,true); // 月度计划继承年度计划部分字段
    }

    private boolean validateAnnual(SavePlanDto dto, ConstraintValidatorContext context,boolean isMonthly) {
        boolean valid = true;
        if (ObjectUtil.isNull(dto.getModelId())) {
            addConstraintViolation(context, "所属型号不能为空", "modelId");
            valid = false;
        }
        if (!isMonthly && ObjectUtil.isNull(dto.getParentId())) {
            addConstraintViolation(context, "合同节点不能为空", "parentId");
            valid = false;
        }
        if (StrUtil.isBlank(dto.getDevelopmentStage())) {
            addConstraintViolation(context, "研制阶段不能为空", "developmentStage");
            valid = false;
        }
        if (StrUtil.isBlank(dto.getCompletionFormat())) {
            addConstraintViolation(context, "完成形式不能为空", "completionFormat");
            valid = false;
        }

        valid &= validateCommonApprovalFields(dto, context, false); // 不包含调整人ID
        return valid;
    }

    private boolean validateAerospace(SavePlanDto dto, ConstraintValidatorContext context) {
        boolean valid = true;
        if (StrUtil.isBlank(dto.getProjectInfo())) {
            addConstraintViolation(context, "所属项目不能为空", "projectInfo");
            valid = false;
        }
        if (StrUtil.isBlank(dto.getPlanLabel())) {
            addConstraintViolation(context, "计划标签必须不能为空", "planLabel");
            valid = false;
        }

        valid &= validateCommonApprovalFields(dto, context, false);
        return valid;
    }

    private boolean validateDepartment(SavePlanDto dto, ConstraintValidatorContext context) {
        boolean valid = true;
        if (StrUtil.isBlank(dto.getProjectInfo())) {
            addConstraintViolation(context, "所属项目不能为空", "projectInfo");
            valid = false;
        }
        if (StrUtil.isBlank(dto.getPlanLabel())) {
            addConstraintViolation(context, "专业室不能为空", "planLabel");
            valid = false;
        }
        if (StrUtil.isBlank(dto.getDevGroup())) {
            addConstraintViolation(context, "专业组不能为空", "devGroup");
            valid = false;
        }
        if (StrUtil.isBlank(dto.getPlanLevel())) {
            addConstraintViolation(context, "计划类型不能为空", "planLevel");
            valid = false;
        }

        valid &= validateCommonApprovalFields(dto, context, true); // 包含调整人ID
        return valid;
    }

    private boolean validateCommonApprovalFields(SavePlanDto dto, ConstraintValidatorContext context, boolean includeAdjust) {
//        boolean valid = true;
//        if (ObjectUtil.isNull(dto.getCompletionApproveId())) {
//            addConstraintViolation(context, "完成校对人ID不能为空", "completionApproveId");
//            valid = false;
//        }
//        if (ObjectUtil.isNull(dto.getUpdateApproveId())) {
//            addConstraintViolation(context, "更新校对人ID不能为空", "updateApproveId");
//            valid = false;
//        }
//        if (ObjectUtil.isNull(dto.getDeleteApproveId())) {
//            addConstraintViolation(context, "删除校对人ID不能为空", "deleteApproveId");
//            valid = false;
//        }
//        if (includeAdjust && ObjectUtil.isNull(dto.getAdjustApproveId())) {
//            addConstraintViolation(context, "调整校对人ID不能为空", "adjustApproveId");
//            valid = false;
//        }
        return true;
    }

    private void addConstraintViolation(ConstraintValidatorContext context, String message, String fieldName) {
        context.buildConstraintViolationWithTemplate(message)
                .addPropertyNode(fieldName)
                .addConstraintViolation();
    }
}

