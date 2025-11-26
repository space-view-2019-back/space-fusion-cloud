package com.sf.biz.model.vo.budget;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class BudgetConfigPreviewVO {

   /**
    * 栏目预览详情
    */
   private List<BudgetConfigPreviewDetailVO> detailList = new ArrayList<>();


   /**
    * 标题列表
    */
   private List<BudgetConfigPreviewDetailVO> titleList = new ArrayList<>();


}
