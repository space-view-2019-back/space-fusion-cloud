"""
参数分类器测试
从数据库查询参数数据，进行分类并打印结果
"""

import asyncio
import logging
import webbrowser
from typing import List

from sqlmodel import Session, select

from core.cache import initialize_caches
from core.database import engine
from models.b_param import BParam
from utils.param_classifier import classify_and_print_params, export_classification_to_html


async def main():
    """测试参数分类功能"""
    print("=== 参数分类器测试 ===\n")

    # 配置日志
    logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(name)s - %(levelname)s - %(message)s')

    # 0. 初始化应用组件 (缓存等)
    print("0. 初始化应用缓存...")
    try:
        initialize_caches()
        print("✅ 缓存初始化成功。")
    except Exception as e:
        print(f"❌ 缓存初始化失败: {e}")
        print("请检查数据库连接配置 (.env) 和网络是否正常。")
        return

    # 1. 从数据库查询参数数据
    print("\n1. 从数据库查询参数数据...")
    satellite_id = 20
    target_pkg_id = 1632985252131504130

    with Session(engine) as session:
        # 查询指定卫星和包的参数
        statement = (
            select(BParam)
            .where(BParam.satellite_id == satellite_id)
            # .where(BParam.pkg_id == target_pkg_id)
            .order_by(BParam.para_code)
            # .limit(50)  # 限制数量以便观察
        )
        results = session.exec(statement)
        params: List[BParam] = results.all()

    print(f"✅ 查询完成，获取到 {len(params)} 个参数")

    if not params:
        print("❌ 未找到任何参数，请检查查询条件。")
        return

    # 2. 执行参数分类并显示结果
    print(f"\n2. 执行参数分类...")
    classification_results = classify_and_print_params(params)
    # 导出为HTML
    export_classification_to_html(params, classification_results)
    # 自动用默认浏览器打开
    webbrowser.open('param_classification.html')
    print("\n✅ 参数分类测试完成!")


if __name__ == "__main__":
    asyncio.run(main())
