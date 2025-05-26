from dataclasses import dataclass
from pathlib import Path
from typing import List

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
    speaker: str | None = None  # 说话人ID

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
                        start_ms: int,
                        end_ms: int,
                        audio_data: np.ndarray,
                        ) -> 'SpeechSegment':
        """
        从VAD结果创建语音段对象，仅在检测到有效的起始点和结束点时创建
        
        参数:
            audio_data: 音频数据
            start_ms: 起始时间（毫秒），必须是有效值
            end_ms: 结束时间（毫秒），必须是有效值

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
        )

    @staticmethod
    def merge_adjacent_segments(segments: List['SpeechSegment'], time_threshold_ms: int = 5000) -> List[
        'SpeechSegment']:
        """
        合并相邻且属于同一说话人的语音段
        
        参数:
            segments (List[SpeechSegment]): 语音段列表
            time_threshold_ms (int): 两个语音段之间的最大时间间隔阈值，单位为毫秒，默认5000ms（5秒）
            
        返回:
            List[SpeechSegment]: 合并后的语音段列表
        """
        if not segments or len(segments) < 2:
            return segments

        # 按开始时间排序
        sorted_segments = sorted(segments, key=lambda x: x.start_ms)

        # 用于存储合并后的结果
        merged_segments = []
        current_segment = sorted_segments[0]

        for next_segment in sorted_segments[1:]:
            # 检查是否为同一说话人且时间间隔小于阈值
            same_speaker = (current_segment.speaker == next_segment.speaker and
                            current_segment.speaker is not None)
            time_diff = next_segment.start_ms - current_segment.end_ms

            if same_speaker and time_diff < time_threshold_ms:
                # 合并两个语音段
                # 保留较早的开始时间
                start_ms = current_segment.start_ms
                # 使用较晚的结束时间
                end_ms = max(current_segment.end_ms, next_segment.end_ms)

                # 合并音频数据（这里只是简单的拼接，实际应用中可能需要更复杂的处理）
                # 注意：在实际应用中可能需要根据采样率等信息重新构建音频数据
                combined_audio = np.concatenate((current_segment.audio, next_segment.audio))

                # 合并文本
                combined_asr_text = f"{current_segment.asr_text}{next_segment.asr_text}"
                combined_punc_text = f"{current_segment.punc_text}{next_segment.punc_text}"

                # 创建新的合并后的语音段
                current_segment = SpeechSegment(
                    start_ms=start_ms,
                    end_ms=end_ms,
                    audio=combined_audio,
                    asr_text=combined_asr_text,
                    punc_text=combined_punc_text,
                    speaker=current_segment.speaker
                )
            else:
                # 如果不满足合并条件，将当前段添加到结果中，并将下一段设为当前段
                merged_segments.append(current_segment)
                current_segment = next_segment

        # 添加最后处理的语音段
        merged_segments.append(current_segment)

        return merged_segments

    @staticmethod
    def save_human_readable_transcript(output_dir_path: Path, audio_name: str,
                                       speech_segments: List['SpeechSegment']) -> None:
        """
        生成人类可读的转写文本文件，按时间戳排序所有说话人的文本
        
        将speech_segments列表中的元素输出到音频目录下形成文本文件
        
        参数:
            output_dir_path (Path): 输出目录路径
            audio_name (str): 音频文件名（不含扩展名）
            speech_segments (List[SpeechSegment]): 已按开始时间排序的语音段列表
        
        返回:
            None
        """
        if not speech_segments:
            print("没有语音段数据，无法生成转写文件")
            return

        # 确保输出目录存在
        output_dir_path.mkdir(parents=True, exist_ok=True)

        # 写入合并文件
        transcript_file = output_dir_path / f"{audio_name}_transcript.txt"
        with open(transcript_file, 'w', encoding='utf-8') as f:
            for segment in speech_segments:
                # 使用发言人ID，如果没有就用"未知"
                speaker_id = segment.speaker if segment.speaker is not None else "未知"

                # 使用紧凑的时间格式
                start_time = AudioUtil.format_time_compact(segment.start_ms)

                f.write(f"Speaker{speaker_id}   {start_time}\n")
                f.write(f"{segment.punc_text}\n\n")

        print(f"已生成人类可读转写文件：{transcript_file}")

    @staticmethod
    def save_ai_optimized_transcript(output_dir_path: Path, audio_name: str,
                                     speech_segments: List['SpeechSegment']) -> None:
        """
        生成针对AI优化的转写文本文件，采用更紧凑的格式以节约token
        
        参数:
            output_dir_path (Path): 输出目录路径
            audio_name (str): 音频文件名（不含扩展名）
            speech_segments (List[SpeechSegment]): 已按开始时间排序的语音段列表
        
        返回:
            None
        """
        if not speech_segments:
            print("没有语音段数据，无法生成转写文件")
            return

        # 确保输出目录存在
        output_dir_path.mkdir(parents=True, exist_ok=True)

        # 写入AI优化的文件
        ai_transcript_file = output_dir_path / f"{audio_name}_ai_optimized.txt"
        with open(ai_transcript_file, 'w', encoding='utf-8') as f:
            for segment in speech_segments:
                # 使用发言人ID，如果没有就用"未知"
                speaker_id = segment.speaker if segment.speaker is not None else "未知"

                # 使用紧凑的时间格式
                start_time = AudioUtil.format_time_compact(segment.start_ms)

                # AI优化格式：[时间]Speaker：说话内容（这里使用“Speaker”替代“说话人”，可节约一个Token）
                f.write(f"[{start_time}]Speaker{speaker_id}：{segment.punc_text}\n")

        print(f"已生成AI优化转写文件：{ai_transcript_file}")
