from dataclasses import dataclass
from pathlib import Path
from typing import Optional, List

import numpy as np

from utils.audio_util import AudioUtil


@dataclass
class SpeechSegment:
    """
    语音段对象，包含VAD检测到的语音段信息和ASR结果
    """
    # VAD检测信息
    start_ms: int  # 起始点（毫秒）
    end_ms: int  # 结束点（毫秒）

    # 音频数据
    audio: np.ndarray  # VAD截取出的音频数据

    # 识别结果
    asr_text: str = ""  # ASR原始结果
    punc_text: str = ""  # 添加标点后的结果

    # 说话人信息
    speaker: Optional[str] = None  # 说话人ID

    @property
    def start_timecode(self) -> str:
        """获取格式化的开始时间"""
        return AudioUtil.milliseconds_to_timecode(self.start_ms)

    @property
    def end_timecode(self) -> str:
        """获取格式化的结束时间"""
        return AudioUtil.milliseconds_to_timecode(self.end_ms)

    def __str__(self) -> str:
        """
        格式化为字符串：[发言人] | 00:00:00 --> 00:00:00 | 文本内容
        """
        # 使用发言人ID，如果没有就用"未知发言人"
        speaker = f"[{self.speaker}]" if self.speaker else "[未知发言人]"

        # 优先使用添加标点后的文本，如果没有则使用原始ASR结果
        text = self.punc_text if self.punc_text else self.asr_text

        return f"{speaker} [{self.start_timecode} --> {self.end_timecode}] ： {text}"

    @classmethod
    def from_vad_result(cls,
                        audio_data: np.ndarray,
                        start_ms: int,
                        end_ms: int,
                        speaker_id: Optional[str] = None) -> 'SpeechSegment':
        """
        从VAD结果创建语音段对象，仅在检测到有效的起始点和结束点时创建
        
        参数:
            audio_data: 音频数据
            start_ms: 起始时间（毫秒），必须是有效值
            end_ms: 结束时间（毫秒），必须是有效值
            speaker_id: 说话人ID
            
        返回:
            SpeechSegment对象
        """
        # 验证起始点和结束点的有效性
        if start_ms < 0 or end_ms < 0 or start_ms >= end_ms:
            raise ValueError("无效的起始点或结束点，必须都为非负值且起始点小于结束点")

        return cls(
            start_ms=start_ms,
            end_ms=end_ms,
            audio=audio_data,
            speaker=speaker_id
        )

    @staticmethod
    def save_merged_transcript(output_dir_path: Path, audio_name: str, speech_segments: List['SpeechSegment']) -> bool:
        """
        生成合并的文本文件，按时间戳排序所有说话人的文本
        
        将speech_segments列表中的元素按start_ms排序，并输出到音频目录下形成文本文件
        
        参数:
            output_dir (Path): 输出目录路径
            audio_name (str): 音频文件名（不含扩展名）
            speech_segments (List[SpeechSegment]): 语音段列表
        
        返回:
            bool: 是否成功生成合并文本
        """
        if not speech_segments:
            print("没有语音段数据，无法生成转写文件")
            return False

        # 确保输出目录存在
        output_dir_path.mkdir(parents=True, exist_ok=True)

        # 按开始时间排序
        sorted_segments = sorted(speech_segments, key=lambda x: x.start_ms)

        # 写入合并文件
        transcript_file = output_dir_path / f"{audio_name}_transcript.txt"
        with open(transcript_file, 'w', encoding='utf-8') as f:
            for segment in sorted_segments:
                # 使用发言人ID，如果没有就用"未知发言人"
                speaker_id = segment.speaker if segment.speaker is not None else "未知"

                # 优先使用添加标点后的文本，如果没有则使用原始ASR结果
                text = segment.punc_text if segment.punc_text else segment.asr_text

                f.write(f"说话人{speaker_id}  [{segment.start_timecode} ~ {segment.end_timecode}]：\n")
                f.write(f"{text}\n\n")

        print(f"已生成合并文本文件：{transcript_file}")
        return True
