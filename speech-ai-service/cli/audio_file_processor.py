from pathlib import Path

import numpy as np
import yaml
from funasr import AutoModel

with open(Path(__file__).parent.absolute() / "config.yaml", 'r', encoding='utf-8') as f:
    config = yaml.safe_load(f)

# 提取模型配置
asr_model_id = config['models']['asr']['id']
asr_model_revision = config['models']['asr']['revision']
vad_model_id = config['models']['vad']['id']
vad_model_revision = config['models']['vad']['revision']
punc_model_id = config['models']['punc']['id']
punc_model_revision = config['models']['punc']['revision']
spk_model_id = config['models']['spk']['id']
spk_model_revision = config['models']['spk']['revision']
common_config = config['models']['common']

from models import SpeechSegment
# 导入新的流式处理器
from utils import AudioUtil, get_hotwords, StringUtil


def process_audio_separation(audio_path: Path, output_dir_path: Path):
    """
    执行音频转写和说话人分离的主要函数
    
    将输入的音频/视频文件进行转写、说话人分离，并生成对应的文本片段。
    
    参数:
        audio_path (Path): 输入的音频/视频文件路径
        output_dir_path (Path): 输出目录路径

    返回:
        dict: 包含转写结果和句子信息
    
    异常:
        Exception: 在文件不存在或处理过程中出错时抛出
    """
    if not audio_path.exists():
        print("输入的文件不存在")
        return None

    print(f'正在进行说话人分离：{audio_path}')
    # 音频预处理
    try:
        audio_bytes = AudioUtil.convert_to_wav(audio_path)

        # 初始化ASR模型
        model = AutoModel(model=asr_model_id, model_revision=asr_model_revision,
                          vad_model=vad_model_id, vad_model_revision=vad_model_revision,
                          vad_kwargs={"max_single_segment_time": 60000},  # VAD模型最大切割音频时长：控制单个语音片段的最大长度，单位为毫秒
                          punc_model=punc_model_id, punc_model_revision=punc_model_revision,
                          spk_model=spk_model_id, spk_model_revision=spk_model_revision,
                          **common_config
                          )

        # 开始处理
        res = model.generate(
            input=audio_bytes,  # 输入数据：音频二进制数据，也可以是音频文件路径、音频样本点或特征
            hotword=get_hotwords(),  # 热词文件路径：每行一个热词或短语，提高这些词的识别优先级
            batch_size_s=60,  # 批处理大小：采用动态batch，控制batch中音频总时长的最大值，单位为秒
            batch_size_threshold_s=30,  # 批处理阈值：当VAD切割后的音频片段时长超过此阈值时，将batch_size设为1，单位为秒
            is_final=True,  # 最终标志：标记当前是完整的音频片段，会进行最彻底的解码和后处理
            sentence_timestamp=False  # 句子时间戳：生成句子级别的时间戳信息，用于字幕生成等场景
        )

        sentence_info = res[0]['sentence_info']
        if not sentence_info:
            print("没有转写结果")
            return None

        # 处理每个语句，直接保存到文件
        speech_segments = []
        for sentence in sentence_info:
            punc_text = StringUtil.remove_repeated_chinese_chars(sentence['text'])

            # 创建SpeechSegment对象并直接保存
            segment = SpeechSegment(
                start_ms=sentence['start'],
                end_ms=sentence['end'],
                audio=np.array([]),  # 空音频数组，因为这里只用于文本保存
                speaker=sentence['spk'],
                asr_text=punc_text,
                punc_text=punc_text,  # 已处理过标点
            )
            speech_segments.append(segment)

        # 合并相邻的语音段
        speech_segments = SpeechSegment.merge_adjacent_segments(speech_segments)

        # 生成转写文本
        SpeechSegment.save_human_readable_transcript(output_dir_path, audio_path.stem, speech_segments)
        SpeechSegment.save_ai_optimized_transcript(output_dir_path, audio_path.stem, speech_segments)

        print(f'{audio_path} 说话人分离完成')
        return speech_segments
    except Exception as e:
        print(f"转写异常：{e}")
        return None
