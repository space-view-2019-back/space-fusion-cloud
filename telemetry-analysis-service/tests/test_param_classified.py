"""
基于规则的参数分类器测试
从数据库查询参数数据，使用基于规则的分类器进行分类，并根据业务规则进行分组和丰富化展示。
"""

import asyncio
import logging
import webbrowser
from typing import List, Dict

from sqlmodel import Session, select

from core.cache import initialize_caches
from core.database import engine
from models.b_param import BParam, ProcIdEnum
from schemas.telemetry_parameter_type import ParameterClassificationRule
from services.param_classifier_service import param_classifier_service


def process_and_generate_report(
        classification_result: Dict[str, str],
        params_map: Dict[str, BParam]
):
    """
    解析分类结果，生成HTML报告并自动打开。

    Args:
        classification_result: 参数分类结果字典 {para_code: category_name}
        params_map: 参数字典 {para_code: BParam_object}
    """
    print("\n3. 生成HTML报告...")

    try:
        # 按分类对参数进行分组
        grouped_params: Dict[str, List[BParam]] = {}
        for para_code, category_name in classification_result.items():
            param_obj = params_map.get(para_code)
            if param_obj:
                grouped_params.setdefault(category_name, []).append(param_obj)

        # 获取分类规则以进行排序
        sorted_rules = ParameterClassificationRule.get_sorted_rules()
        sorted_categories = [rule.category_name for rule in sorted_rules]
        proc_id_map = {member.value: member.display_name for member in ProcIdEnum}

        # 生成HTML
        html = [
            '<!DOCTYPE html>', '<html lang="zh-CN">', '<head>', '<meta charset="UTF-8">',
            '<title>规则化参数分类结果</title>', '<style>',
            'body { font-family: "Segoe UI", "Microsoft YaHei", sans-serif; margin: 20px; background-color: #f9f9f9; }',
            'table { border-collapse: collapse; width: 95%; margin: 25px auto; box-shadow: 0 4px 10px rgba(0,0,0,0.1); border-radius: 8px; overflow: hidden; }',
            'th, td { border: 1px solid #ddd; padding: 12px 15px; text-align: left; word-break: break-all; }',
            'th { background-color: #007ACC; color: white; font-weight: 600; }',
            'caption { font-size: 26px; font-weight: bold; margin: 20px 0; color: #333; }',
            'tr:nth-child(even) { background-color: #f2f2f2; }',
            'tr:hover { background-color: #e0e0e0; }',
            '</style>', '</head>', '<body>'
        ]

        # 按规则优先级顺序生成表格
        for category_name in sorted_categories:
            if category_name in grouped_params:
                param_list = grouped_params[category_name]
                param_list.sort(key=lambda p: p.para_code or "")  # 按 para_code 排序

                html.append(f'<table>')
                html.append(f'<caption>【{category_name}】 ({len(param_list)}个)</caption>')
                html.append('<tr><th>ID</th><th>代号</th><th>名称</th><th>处理方法</th><th>处理描述</th></tr>')
                for p in param_list:
                    proc_name = proc_id_map.get(p.proc_id, "未知")
                    html.append(f'<tr>'
                                f'<td>{p.id}</td>'
                                f'<td>{p.para_code or "N/A"}</td>'
                                f'<td>{p.para_name or "N/A"}</td>'
                                f'<td>{proc_name}</td>'
                                f'<td>{p.proc_desc or ""}</td>'
                                f'</tr>')
                html.append('</table>')

        html.append('</body></html>')

        # 写入文件并打开
        filename = "param_classification_result.html"
        with open(filename, 'w', encoding='utf-8') as f:
            f.write('\n'.join(html))

        webbrowser.open(filename)
        print(f"✅ 报告已生成并自动在浏览器中打开: {filename}")

    except Exception as e:
        print(f"❌ 生成报告时发生错误: {e}")


async def main():
    """测试基于规则的参数分类功能"""
    print("=== 基于规则的参数分类器测试 ===\n")

    # 配置日志
    logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(name)s - %(levelname)s - %(message)s')

    # 0. 初始化缓存
    print("0. 初始化缓存...")
    try:
        initialize_caches()
        print("✅ 缓存初始化成功。")
    except Exception as e:
        print(f"❌ 初始化失败: {e}")
        return

    # 1. 查询参数数据
    print("\n1. 从数据库查询参数数据...")
    satellite_id = 20
    target_pkg_id = 1632985252131504130

    with Session(engine) as session:
        statement = (
            select(BParam)
            .where(BParam.satellite_id == satellite_id)
            # .where(BParam.pkg_id == target_pkg_id)
            .order_by(BParam.para_code)
            # .limit(1000)  # 限制数量以便快速测试
        )
        params: List[BParam] = session.exec(statement).all()

    if not params:
        print("❌ 未找到任何参数。")
        return
    print(f"✅ 查询完成，获取到 {len(params)} 个参数")

    # 2. 调用服务进行分类
    print("\n2. 调用服务进行分类...")
    try:
        classification_result = param_classifier_service.classify_params(params)
        print(f"✅ 分类完成，处理了 {len(classification_result)} 条记录。")

        # 3. 处理并生成报告
        params_map = {p.para_code: p for p in params if p.para_code}
        process_and_generate_report(classification_result, params_map)

    except Exception as e:
        print(f"❌ 分类或处理结果时发生错误: {e}")

    print("\n\n✅ 参数分类测试完成!")


if __name__ == "__main__":
    asyncio.run(main())
