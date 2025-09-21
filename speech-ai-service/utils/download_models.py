import os
from pathlib import Path

import yaml
from modelscope import snapshot_download


def download_models():
    """
    下载用于语音处理的各种模型
    
    这个函数会依次下载以下模型：
    1. 自动语音识别(ASR)模型：用于将中文语音转换成文字文本
    2. 流式自动语音识别(Streaming ASR)模型：用于实时流式语音转文字
    3. 声纹识别(SV)模型：用于识别或验证说话人的身份
    4. 语音活动检测(VAD)模型：用于检测音频片段中是否包含人的语音
    5. 标点恢复模型：用于给文本自动添加标点
    
    参数:
        无
    
    返回:
        None: 函数执行完毕后，所有模型将被下载到指定的缓存目录
    """
    # 加载配置文件
    config_path = Path(__file__).parent.parent.absolute() / "config.yaml"
    with open(config_path, 'r', encoding='utf-8') as f:
        config = yaml.safe_load(f)

    # 获取缓存目录和项目根目录
    cache_dir = config['models']['cache_dir']
    project_root = Path(__file__).parent.parent.absolute()

    # 将相对路径转换为绝对路径
    if not os.path.isabs(cache_dir):
        cache_dir = str(project_root / cache_dir)

    print(f"模型将下载到: {cache_dir}")

    # 确保缓存目录存在
    os.makedirs(cache_dir, exist_ok=True)
    # --- 下载自动语音识别 (Automatic Speech Recognition, ASR) 模型 ---
    # 模型ID: iic/speech_seaco_paraformer_large_asr_nat-zh-cn-16k-common-vocab8404-pytorch
    # 模型地址: https://www.modelscope.cn/models/iic/speech_seaco_paraformer_large_asr_nat-zh-cn-16k-common-vocab8404-pytorch/summary
    # 作用: 用于将中文语音转换成文字文本。这是语音转写的核心模型。
    # 语言: 中文 (zh-cn)
    # 采样率: 16kHz
    # 模型结构/特点: Paraformer (一种高效的非自回归模型), Large (大规模模型)
    asr_config = config['models']['asr']
    print(f"开始下载自动语音识别 (ASR) 模型: {asr_config['id']} (版本: {asr_config['revision']})...")
    snapshot_download(
        asr_config['id'],
        revision=asr_config['revision'],
        cache_dir=cache_dir
    )
    print(f"自动语音识别 (ASR) 模型下载完成。版本: {asr_config['revision']}\n")

    # --- 下载流式自动语音识别 (Streaming ASR) 模型 ---
    # 模型ID: iic/speech_paraformer-large_asr_nat-zh-cn-16k-common-vocab8404-online
    # 模型地址: https://modelscope.cn/models/iic/speech_paraformer-large_asr_nat-zh-cn-16k-common-vocab8404-online
    # 作用: 用于实时流式语音转文字，支持边说边转写，延迟更低
    # 语言: 中文 (zh-cn)
    # 采样率: 16kHz
    # 模型结构/特点: Paraformer Online (流式版本), Large (大规模模型)
    # 配置特点: 支持chunk_size配置 [5, 10, 5] (600ms chunk)
    asr_streaming_config = config['models']['asr-streaming']
    print(
        f"开始下载流式自动语音识别 (Streaming ASR) 模型: {asr_streaming_config['id']} (版本: {asr_streaming_config['revision']})...")
    snapshot_download(
        asr_streaming_config['id'],
        revision=asr_streaming_config['revision'],
        cache_dir=cache_dir
    )
    print(f"流式自动语音识别 (Streaming ASR) 模型下载完成。版本: {asr_streaming_config['revision']}\n")

    # --- 下载声纹识别 (Speaker Verification, SV) 模型 ---
    # 模型ID: iic/speech_campplus_sv_zh-cn_16k-common
    # 模型地址: https://www.modelscope.cn/models/iic/speech_campplus_sv_zh-cn_16k-common
    # 作用: 用于识别或验证说话人的身份。
    #       可以判断两段语音是否来自同一个人，或者将语音与已注册声纹比对。
    # 语言: 中文 (zh-cn)
    # 采样率: 16kHz
    # 模型结构/特点: CAM++（基于密集连接时延神经网络）
    spk_config = config['models']['spk']
    print(f"开始下载声纹识别 (SV) 模型: {spk_config['id']} (版本: {spk_config['revision']})...")
    snapshot_download(
        spk_config['id'],
        revision=spk_config['revision'],
        cache_dir=cache_dir
    )
    print(f"声纹识别 (SV) 模型下载完成。版本: {spk_config['revision']}\n")

    # --- 下载语音活动检测 (Voice Activity Detection, VAD) 模型 ---
    # 模型ID: iic/speech_fsmn_vad_zh-cn-16k-common-pytorch
    # 模型地址: https://www.modelscope.cn/models/iic/speech_fsmn_vad_zh-cn-16k-common-pytorch
    # 作用: 用于检测音频片段中是否包含人的语音。
    #       区分语音段和非语音段（如静音、背景噪音）。
    # 语言: 中文 (zh-cn)
    # 采样率: 16kHz
    # 模型结构/特点: FSMN (Feedforward Sequential Memory Network)
    vad_config = config['models']['vad']
    print(f"开始下载语音活动检测 (VAD) 模型: {vad_config['id']} (版本: {vad_config['revision']})...")
    snapshot_download(
        vad_config['id'],
        revision=vad_config['revision'],
        cache_dir=cache_dir
    )
    print(f"语音活动检测 (VAD) 模型下载完成。版本: {vad_config['revision']}\n")

    # --- 下载标点恢复 (Punctuation Restoration) 模型 ---
    # 模型ID: iic/punc_ct-transformer_zh-cn-common-vocab272727-pytorch
    # 模型地址: https://www.modelscope.cn/models/iic/punc_ct-transformer_zh-cn-common-vocab272727-pytorch
    # 作用: 用于给没有标点符号的文本（通常是ASR的原始输出）自动添加标点。
    # 语言: 中文 (zh-cn)
    # 模型结构/特点: CT-Transformer (Controllable Time-delay Transformer, 基于Transformer)
    punc_config = config['models']['punc']
    print(f"开始下载标点恢复模型: {punc_config['id']} (版本: {punc_config['revision']})...")
    snapshot_download(
        punc_config['id'],
        revision=punc_config['revision'],
        cache_dir=cache_dir
    )
    print(f"标点恢复模型下载完成。版本: {punc_config['revision']}\n")


if __name__ == "__main__":
    print("准备开始下载所有模型...\n")
    download_models()
    print("全部模型下载完成！")
