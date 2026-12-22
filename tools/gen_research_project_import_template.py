# -*- coding: utf-8 -*-
"""
生成「在研项目导入模板.xlsx」（数据工作表名固定为「项目导入」，与后端一致）

口径：在研项目（签约转化）。含在研扩展字段（合同总额/是否签署合同/交付时间/
直接成本上限额/人工上限额/间接分摊上限额/目标利润）——在研类型下这些字段必填；
以及非必填的实际发生额与回款额（已收款/到期未收款/直接成本支出/人工支出/间接分摊支出）。
「市场开拓 / 在研」不再作为模板列，由导入接口的 type 参数指定（1-市场开拓，2-在研）。

列集与后端 ProjectExcelParser / ProjectCreateDTO 对齐：
项目代号、项目名称、项目类型、项目分类、用户、项目负责人、责任部门、用户初步诉求，
外加在研扩展字段与周进展动态列「本周工作进展（截至M月D日）」。

⚠ V0.8 变更：两个分类字段的中文名互换
   - 「项目类型」= 型号/单机产品销售/协外/预先研究/自主研发（决定项目代号生成规则）
   - 「项目分类」= 整星/平台、单机产品/软件、地面设备/服务（标记产品线）

表头解析规则（后端 ProjectExcelParser）：去 *、去空白、全角括号转半角、去末尾单位括号；
「序号」等未识别列会被忽略；周进展列由列名括号内日期推导周期（截至日，含当天共 7 天）。
"""
import os
from openpyxl import Workbook
from openpyxl.styles import Font, PatternFill, Alignment, Border, Side
from openpyxl.utils import get_column_letter
from openpyxl.worksheet.datavalidation import DataValidation

OUT_DIR = r"H:\表格模板"
OUT_FILE = os.path.join(OUT_DIR, "在研项目导入模板.xlsx")

DATA_SHEET = "项目导入"  # 必须与后端 ProjectExcelParser.SHEET_NAME 一致，否则走「第一个含表头的工作表」兜底
HELP_SHEET = "填写说明"

HEADER_FILL = PatternFill("solid", fgColor="D9E1F2")
REQUIRED_FILL = PatternFill("solid", fgColor="FCE4D6")
WEEKLY_FILL = PatternFill("solid", fgColor="E2EFDA")
TITLE_FONT = Font(bold=True, size=11)
THIN = Side(style="thin", color="BFBFBF")
BORDER = Border(left=THIN, right=THIN, top=THIN, bottom=THIN)

# (表头, 列宽, 必填, 下拉项)
COLUMNS = [
    ("序号", 6, False, None),
    ("项目代号", 16, False, None),
    ("项目名称*", 30, True, None),
    ("项目类型*", 16, True, "型号,单机产品销售,协外,预先研究,自主研发"),
    ("项目分类*", 18, True, "整星/平台,单机产品/软件,地面设备/服务"),
    ("用户*", 28, True, None),
    ("项目负责人*", 14, True, None),
    ("责任部门*", 18, True, None),
    ("用户初步诉求", 32, False, None),
    ("合同总额*", 14, True, None),
    ("是否签署合同*", 14, True, "是,否"),
    ("交付时间*", 16, True, None),
    ("直接成本支出上限额*", 18, True, None),
    ("人工支出上限额*", 18, True, None),
    ("间接分摊支出上限额*", 20, True, None),
    ("目标利润*", 14, True, None),
    ("已收款", 14, False, None),
    ("到期未收款", 14, False, None),
    ("直接成本支出", 18, False, None),
    ("人工支出", 16, False, None),
    ("间接分摊支出", 18, False, None),
]

# 周进展动态列：按周分隔，列名中的日期决定周期（截至日，含当天共 7 天）
WEEKLY_HEADERS = [
    "本周工作进展（截至11月29日）",
    "本周工作进展（截至12月6日）",
    "本周工作进展（截至12月13日）",
    "本周工作进展（截至12月20日）",
]

SAMPLE = {
    "序号": 1,
    "项目代号": "XH21015",
    "项目名称": "某某卫星平台姿轨控软件研制",
    "项目类型": "型号",
    "项目分类": "整星/平台",
    "用户": "北京微纳星空股份有限公司",
    "项目负责人": "张三",
    "责任部门": "卫星总体部",
    "用户初步诉求": "希望完成姿轨控算法验证与软件交付",
    "合同总额": 120.00,
    "是否签署合同": "是",
    "交付时间": "2027-06-30",
    "直接成本支出上限额": 80.00,
    "人工支出上限额": 20.00,
    "间接分摊支出上限额": 10.00,
    "目标利润": 15.00,
    "已收款": 60.00,
    "到期未收款": 10.00,
    "直接成本支出": 55.00,
    "人工支出": 12.00,
    "间接分摊支出": 8.00,
    WEEKLY_HEADERS[0]: "完成客户需求调研与方案初稿",
    WEEKLY_HEADERS[1]: "完成总体方案评审",
    WEEKLY_HEADERS[2]: "完成初样机试制",
    WEEKLY_HEADERS[3]: "完成技术指标分解",
}


def build_data_sheet(ws):
    for idx, (title, width, required, _) in enumerate(COLUMNS, start=1):
        cell = ws.cell(row=1, column=idx, value=title)
        cell.font = TITLE_FONT
        cell.fill = REQUIRED_FILL if required else HEADER_FILL
        cell.alignment = Alignment(horizontal="center", vertical="center", wrap_text=True)
        cell.border = BORDER
        ws.column_dimensions[get_column_letter(idx)].width = width

    weekly_start = len(COLUMNS) + 1
    for offset, title in enumerate(WEEKLY_HEADERS):
        col = weekly_start + offset
        cell = ws.cell(row=1, column=col, value=title)
        cell.font = TITLE_FONT
        cell.fill = WEEKLY_FILL
        cell.alignment = Alignment(horizontal="center", vertical="center", wrap_text=True)
        cell.border = BORDER
        ws.column_dimensions[get_column_letter(col)].width = 30

    ws.row_dimensions[1].height = 30
    ws.freeze_panes = "A2"

    # 示例行（导入前请删除）
    for idx, (title, _, _, _) in enumerate(COLUMNS, start=1):
        cell = ws.cell(row=2, column=idx, value=SAMPLE.get(title.rstrip("*")))
        cell.border = BORDER
        cell.alignment = Alignment(vertical="center", wrap_text=True)
    for offset, title in enumerate(WEEKLY_HEADERS):
        cell = ws.cell(row=2, column=weekly_start + offset, value=SAMPLE.get(title))
        cell.border = BORDER
        cell.alignment = Alignment(vertical="center", wrap_text=True)

    # 枚举列下拉（覆盖示例行以下 1000 行）
    for idx, (_, _, _, options) in enumerate(COLUMNS, start=1):
        if not options:
            continue
        letter = get_column_letter(idx)
        dv = DataValidation(type="list", formula1='"%s"' % options, allow_blank=True, showDropDown=False)
        dv.error = "请填写枚举取值"
        dv.errorTitle = "取值不合法"
        ws.add_data_validation(dv)
        dv.add("%s3:%s1000" % (letter, letter))


def build_help_sheet(ws):
    rows = [
        ["在研项目导入 —— 填写说明", "", "", "", "", ""],
        ["一行一个在研项目；示例行（第 2 行）导入前请删除", "", "", "", "", ""],
        ["本模板用于「在研」项目：导入接口须指定类型参数 type=2（在研）；若指定为 1（市场开拓），在研字段将被忽略", "", "", "", "", ""],
        ["⚠ 分类列已互换：「项目类型」填 型号/协外…；「项目分类」填 整星/平台…（与旧模板相反，勿用旧模板）", "", "", "", "", ""],
        ["列名", "是否必填", "格式 / 取值", "填写说明", "示例", ""],
    ]
    rows += [
        ["序号", "非必填", "正整数", "仅为行标识，不参与导入，可不填", "1", ""],
        ["项目代号", "非必填", "文本，最长 100 字", "作为同一性判据：填写后命中已有项目则复用该记录并转为在研，未命中则以该代号新建；留空则由系统按项目类型的编号规则自动生成（无唯一标识，重复导入会产生重复项目）", "XH21015", ""],
        ["项目名称", "必填", "文本，最长 200 字", "项目全称，全系统唯一", "某某卫星平台姿轨控软件研制", ""],
        ["项目类型", "必填", "型号 / 单机产品销售 / 协外 / 预先研究 / 自主研发", "决定项目代号的生成规则（前缀 XH / CP / XW / YY / ZY）；可填标识 1~5", "型号", ""],
        ["项目分类", "必填", "整星/平台 / 单机产品/软件 / 地面设备/服务", "标记项目所属产品线；可填标识 1~3，也可填简写「整星」「平台」「软件」「服务」", "整星/平台", ""],
        ["用户", "必填", "文本，最长 200 字", "委托方 / 客户单位名称", "北京微纳星空股份有限公司", ""],
        ["项目负责人", "必填", "人员姓名", "填真实姓名，导入时由系统匹配为人员 ID；匹配不到时该行保存失败", "张三", ""],
        ["责任部门", "必填", "部门名称", "填真实部门名称，导入时由系统匹配为部门 ID；匹配不到时按项目负责人所属部门兜底", "卫星总体部", ""],
        ["用户初步诉求", "非必填", "文本，最长 1000 字", "客户原始需求描述", "希望完成姿轨控算法验证与软件交付", ""],
        ["合同总额", "必填", "金额（万元），最多两位小数", "在研字段：项目合同总金额", "120.00", ""],
        ["是否签署合同", "必填", "是 / 否", "在研字段；也兼容 true/false、1/0", "是", ""],
        ["交付时间", "必填", "yyyy-MM-dd", "在研字段；兼容 yyyy/M/d、yyyy年M月d日", "2027-06-30", ""],
        ["直接成本支出上限额", "必填", "金额（万元），最多两位小数", "在研字段", "80.00", ""],
        ["人工支出上限额", "必填", "金额（万元），最多两位小数", "在研字段", "20.00", ""],
        ["间接分摊支出上限额", "必填", "金额（万元），最多两位小数", "在研字段", "10.00", ""],
        ["目标利润", "必填", "金额（万元），最多两位小数", "在研字段", "15.00", ""],
        ["已收款", "非必填", "金额（万元），最多两位小数", "在研字段：已到账回款额", "60.00", ""],
        ["到期未收款", "非必填", "金额（万元），最多两位小数", "在研字段：已到期但未收到的款项", "10.00", ""],
        ["直接成本支出", "非必填", "金额（万元），最多两位小数", "在研字段：直接成本实际发生额", "55.00", ""],
        ["人工支出", "非必填", "金额（万元），最多两位小数", "在研字段：人工成本实际发生额", "12.00", ""],
        ["间接分摊支出", "非必填", "金额（万元），最多两位小数", "在研字段：间接成本实际发生额", "8.00", ""],
    ]
    for title in WEEKLY_HEADERS:
        rows.append([
            title, "非必填", "文本", "该周工作进展；列名中的日期为该周截止日（含当天共 7 天），无进展的周留空即可", "完成总体方案评审", "",
        ])
    rows += [
        ["", "", "", "", "", ""],
        ["注意事项", "", "", "", "", ""],
        ["多余列", "", "", "", "模板中不参与解析的辅助列会被忽略，不影响其他列", "", ""],
        ["批量保存", "", "", "", "导入解析后需调用「批量保存」接口落库；任一行不合法则整批不保存，并汇总错误行号与原因", "", ""],
        ["重复导入", "", "", "", "未填「项目代号」时重复导入同一份文件会产生重复项目", "", ""],
        ["金额单位", "", "", "", "所有金额列单位均为万元", "", ""],
    ]
    for row in rows:
        ws.append(row)

    ws.column_dimensions["A"].width = 26
    ws.column_dimensions["B"].width = 10
    ws.column_dimensions["C"].width = 34
    ws.column_dimensions["D"].width = 60
    ws.column_dimensions["E"].width = 28
    ws.column_dimensions["F"].width = 4

    ws["A1"].font = Font(bold=True, size=13)
    for r in (5, len(rows) - 6):
        for c in range(1, 7):
            ws.cell(row=r, column=c).font = Font(bold=True)
    for r in range(1, ws.max_row + 1):
        for c in range(1, 7):
            cell = ws.cell(row=r, column=c)
            cell.alignment = Alignment(vertical="center", wrap_text=True)


def main():
    os.makedirs(OUT_DIR, exist_ok=True)
    wb = Workbook()
    data_ws = wb.active
    data_ws.title = DATA_SHEET
    build_data_sheet(data_ws)
    build_help_sheet(wb.create_sheet(HELP_SHEET))
    wb.save(OUT_FILE)
    print("saved:", OUT_FILE)


if __name__ == "__main__":
    main()
