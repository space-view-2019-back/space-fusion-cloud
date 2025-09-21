from pathlib import Path

# 全局变量，用于缓存热词
_cached_hotwords = None


def get_hotwords():
    """
    获取热词。如果热词已加载则直接返回缓存结果，否则从文件加载
    
    返回:
        str: 处理后的热词内容
    """
    global _cached_hotwords
    if _cached_hotwords is None:
        _cached_hotwords = _load_hotwords()
    return _cached_hotwords


def _load_hotwords():
    """
    读取热词文件并返回处理后的内容
    
    自动读取hotwords目录下的所有文件，执行去重操作，将去重结果写回文件，
    并返回空格分隔的热词字符串

    返回:
        str: 处理后的热词内容
    """
    # 获取hotwords目录路径
    hotwords_dir = Path(__file__).parent.parent.absolute() / 'hotwords'

    if not hotwords_dir.exists():
        print(f"警告: 热词目录不存在 - {hotwords_dir}")
        return ""

    # 存储所有热词的列表
    all_hotwords = []

    # 处理目录下的每个文件
    for file_path in hotwords_dir.glob('*.txt'):
        process_hotword_file(file_path, all_hotwords)

    # 将所有热词合并为一个以空格分隔的字符串
    hot_words_content = ' '.join(all_hotwords)

    print(f"总共加载热词 {len(all_hotwords)} 个")
    return hot_words_content


def process_hotword_file(file_path, all_hotwords=None):
    """
    处理单个热词文件，执行去重操作，并将结果写回文件
    
    参数:
        file_path (Path): 热词文件路径
        all_hotwords (list, 可选): 用于收集所有热词的列表，如果提供则将处理后的热词添加到此列表
    
    返回:
        list: 处理后的热词列表
    """
    try:
        with open(file_path, 'r', encoding='utf-8') as f:
            # 读取原始热词，以逗号分隔
            raw_hotwords_str = f.read()
            original_hotwords = [hw.strip() for hw in raw_hotwords_str.split(',') if hw.strip()]

        print(f"从 {file_path.name} 读取到热词 {len(original_hotwords)} 个")

        # 去重处理
        unique_hotwords, duplicates = deduplicate_hotwords(original_hotwords)

        if duplicates:
            print(f"文件 {file_path.name} 中检测到重复热词: [{', '.join(duplicates)}]")

            # 自动将去重后的热词写回文件（完全覆盖原文件内容）
            with open(file_path, 'w', encoding='utf-8') as f:
                f.write(','.join(unique_hotwords))
            print(f"已将去重后的热词写回文件 {file_path.name}")

        if len(unique_hotwords) == len(original_hotwords):
            print(f"文件 {file_path.name} 无重复热词数据")
        else:
            print(f"文件 {file_path.name} 去重后热词 {len(unique_hotwords)} 个")

        # 如果提供了all_hotwords列表，将处理后的热词添加到此列表
        if all_hotwords is not None:
            all_hotwords.extend(unique_hotwords)

        return unique_hotwords

    except Exception as e:
        print(f"处理热词文件 {file_path} 时出错: {str(e)}")
        return []


def deduplicate_hotwords(hotwords):
    """
    对热词列表进行去重
    
    参数:
        hotwords (list): 原始热词列表
    
    返回:
        tuple: (去重后的热词列表, 重复热词列表)
    """
    # 去重处理
    unique_hotwords = []
    duplicates = []
    seen = set()

    for hw in hotwords:
        if hw in seen:
            if hw not in duplicates:  # 避免重复记录同一个重复词
                duplicates.append(hw)
        else:
            seen.add(hw)
            unique_hotwords.append(hw)

    return unique_hotwords, duplicates
