from dataclasses import dataclass, field
from pathlib import Path
from typing import List, Optional

import numpy as np
import yaml

from utils.audio_util import AudioUtil

# 加载配置文件
config_path = Path(__file__).parent.parent.absolute() / "config.yaml"
with open(config_path, 'r', encoding='utf-8') as f:
    config = yaml.safe_load(f)


@dataclass
class SpeechSegment:
    """
    语音段对象，包含VAD检测到的语音段信息和ASR结果
    
    音频处理规则：
        - 从缓存拉取不定长音频数据
        - 每600ms触发一次流式ASR处理
    """

    # 音频处理配置
    SAMPLE_RATE = config['streaming']['sample_rate']  # 采样率
    STREAMING_ASR_INTERVAL_MS = config['models']['asr-streaming']['config']['chunk_size'][
                                    1] * 60  # 流式ASR触发间隔(毫秒)

    # VAD检测信息
    start_ms: Optional[int] = None  # 起始点（毫秒，绝对时间）
    end_ms: Optional[int] = None  # 结束点（毫秒，绝对时间）
    current_ms: Optional[int] = None  # 当前音频数据的结束时间（毫秒，绝对时间）

    # 音频数据
    audio: np.ndarray = field(default_factory=lambda: np.array([], dtype=np.float32))  # 音频数据

    # 识别结果
    asr_text: str = ""  # ASR原始结果
    punc_text: str = ""  # 添加标点后的结果

    # 流式识别结果
    streaming_asr_text: str = ""  # 流式ASR累积结果
    streaming_punc_text: str = ""  # 流式标点补全结果

    # 说话人信息
    speaker: str | None = None  # 说话人ID

    # 内部状态
    _last_processed_samples: int = field(default=0, init=False)  # 已流式处理的样本数

    def append_audio(self,
                     audio_data: np.ndarray,
                     asr_streaming_model=None,
                     punc_model=None,
                     asr_streaming_cache=None):
        """
        从缓存追加音频数据到语音段，每积累到指定时长就触发流式ASR
        
        参数:
            audio_data: 从缓存拉取的音频数据（不定长）
            asr_streaming_model: 流式ASR模型
            punc_model: 标点符号模型
            asr_streaming_cache: ASR流式缓存
        """
        if len(audio_data) == 0:
            return

        # 追加音频数据
        if len(self.audio) == 0:
            self.audio = audio_data.copy()
            print(f"[语音段] 开始接收缓存音频数据: {len(audio_data)} 样本")
        else:
            self.audio = np.concatenate([self.audio, audio_data])

        # 更新当前音频时间
        self._update_current_time()

        # 计算流式ASR处理逻辑
        streaming_chunk_samples = int(self.STREAMING_ASR_INTERVAL_MS * self.SAMPLE_RATE / 1000)
        available_new_samples = len(self.audio) - self._last_processed_samples

        # 计算可以处理多少个完整的600ms音频块
        if available_new_samples >= streaming_chunk_samples and asr_streaming_model is not None and asr_streaming_cache is not None:
            # 计算完整的600ms块数量
            complete_chunks = available_new_samples // streaming_chunk_samples
            samples_to_process = complete_chunks * streaming_chunk_samples

            if samples_to_process > 0:
                # 提取完整的600ms音频块进行流式处理
                start_sample = self._last_processed_samples
                end_sample = self._last_processed_samples + samples_to_process
                audio_chunk_to_process = self.audio[start_sample:end_sample]

                self._process_streaming_asr_with_audio(
                    audio_chunk_to_process,
                    asr_streaming_model,
                    punc_model,
                    asr_streaming_cache
                )

                # 更新已处理的样本数（只更新实际处理的完整块）
                self._last_processed_samples += samples_to_process

    def _update_current_time(self):
        """更新当前音频数据对应的结束时间"""
        if self.start_ms is not None:
            audio_duration_ms = len(self.audio) * 1000 / self.SAMPLE_RATE
            self.current_ms = self.start_ms + int(audio_duration_ms)

    def get_current_audio_end_time(self) -> int:
        """
        获取当前音频数据对应的结束时间戳
        
        返回:
            当前音频结束时间戳(毫秒)
        """
        if self.current_ms is None:
            self._update_current_time()
        return self.current_ms

    def finalize_transcription(self,
                               asr_streaming_model=None,
                               punc_model=None,
                               asr_streaming_cache=None,
                               asr_model=None):
        """
        完成语音段的最终转写处理

        参数:
            asr_streaming_model: 流式ASR模型
            punc_model: 标点符号模型
            asr_streaming_cache: ASR流式缓存
            asr_model: 非流式ASR模型
        """
        if len(self.audio) == 0:
            return

        # 处理剩余未流式处理的音频
        if self._last_processed_samples < len(self.audio):
            remaining_audio = self.audio[self._last_processed_samples:]
            if len(remaining_audio) > 0 and asr_streaming_model is not None:
                self._process_streaming_asr_with_audio(
                    remaining_audio,
                    asr_streaming_model,
                    punc_model,
                    asr_streaming_cache,
                    is_final=True
                )

        # 使用完整ASR模型进行最终转写
        if asr_model is not None:
            print(f"[语音段] 开始完整ASR处理，音频长度: {len(self.audio)} 样本")
            self._process_final_asr_with_models(asr_model, punc_model)

    def _process_streaming_asr_with_audio(self,
                                          audio_data: np.ndarray,
                                          asr_streaming_model,
                                          punc_model,
                                          asr_streaming_cache,
                                          is_final=False):
        """
        使用指定的音频数据进行流式ASR处理

        参数:
            audio_data: 要处理的音频数据
            asr_streaming_model: 流式ASR模型
            punc_model: 标点符号模型
            asr_streaming_cache: ASR流式缓存
            is_final: 是否为最终处理
        """
        if not asr_streaming_model or not punc_model:
            raise ValueError("流式ASR模型或标点符号模型为空")

        try:
            if len(audio_data) == 0:
                return

            # 调用流式ASR模型
            asr_streaming_config = config['models']['asr-streaming']['config']
            res = asr_streaming_model.generate(
                input=audio_data,
                cache=asr_streaming_cache,
                is_final=is_final,
                chunk_size=asr_streaming_config['chunk_size'],
                encoder_chunk_look_back=asr_streaming_config['encoder_chunk_look_back'],
                decoder_chunk_look_back=asr_streaming_config['decoder_chunk_look_back']
            )

            if res and len(res) > 0:
                segment_text = res[0].get('text', '')
                if segment_text:
                    # 去除重复字符
                    from utils import StringUtil
                    clean_text = StringUtil.remove_all_chinese_repetitions(segment_text)

                    if clean_text.strip():
                        # 追加到流式ASR文本
                        self.streaming_asr_text += clean_text.strip()
                        print(f"\n[实时转写] 新增内容: {clean_text.strip()}")

                    # 对整个streaming_asr_text进行标点补全
                    punc_result = punc_model.generate(input=self.streaming_asr_text)
                    if punc_result and len(punc_result) > 0:
                        self.streaming_punc_text = punc_result[0].get('text', self.streaming_asr_text)
                        print(f"[实时转写] 累积内容: {self.streaming_punc_text}")

                    print("-" * 60)

        except Exception as e:
            print(f"[流式ASR错误] {e}")

    def _process_final_asr_with_models(self, asr_model, punc_model):
        """使用提供的模型进行最终全量ASR处理"""
        if not asr_model or not punc_model:
            raise ValueError("非流式ASR模型或标点符号模型为空")

        try:
            if len(self.audio) > 0:
                # 获取热词
                from utils import get_hotwords
                hotwords = get_hotwords()

                # 调用非流式ASR模型进行完整识别
                res = asr_model.generate(
                    cache={},  # 使用空缓存，确保每次识别是独立的
                    input=self.audio,
                    hotword=hotwords,
                    is_final=True,
                    sentence_timestamp=False,
                )

                if res and len(res) > 0:
                    segment_text = res[0].get('text', '')
                    if segment_text:
                        # 去除重复字符
                        from utils import StringUtil
                        self.asr_text = StringUtil.remove_all_chinese_repetitions(segment_text).strip().replace(" ", "")

                        # 进行标点补全
                        punc_result = punc_model.generate(input=self.asr_text)
                        if punc_result and len(punc_result) > 0:
                            self.punc_text = punc_result[0].get('text', self.asr_text)

                        print(f"[全量转写] 最终转写结果: {self.punc_text}")

                        # 对比显示
                        if self.streaming_punc_text and self.punc_text != self.streaming_punc_text:
                            print("-" * 60)
                            print('实时转写与全量转写结果存在差异')
                            print(f"[对比] 实时转写: {self.streaming_punc_text}")
                            print(f"[对比] 全量转写: {self.punc_text}")

                        print("=" * 60)

        except Exception as e:
            print(f"最终ASR处理异常: {e}")
            # 如果最终ASR失败，使用流式结果作为备选
            if not self.asr_text and self.streaming_asr_text:
                self.asr_text = self.streaming_asr_text
                self.punc_text = self.streaming_punc_text if self.streaming_punc_text else self.streaming_asr_text

    def set_start_time(self, start_ms: int):
        """设置语音段开始时间"""
        self.start_ms = start_ms
        # 初始时，当前时间就是开始时间
        if len(self.audio) == 0:
            self.current_ms = start_ms

    def set_end_time(self, end_ms: int):
        """设置语音段结束时间"""
        self.end_ms = end_ms

    @property
    def start_timecode(self) -> str:
        """获取格式化的开始时间"""
        return AudioUtil.ms_to_timecode(self.start_ms)

    @property
    def end_timecode(self) -> str:
        """获取格式化的结束时间"""
        return AudioUtil.ms_to_timecode(self.end_ms)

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
    def _merge_adjacent_segments(segments: List['SpeechSegment'], time_threshold_ms: int = 60000) -> List[
        'SpeechSegment']:
        """
        合并相邻且属于同一说话人的语音段

        参数:
            segments (List[SpeechSegment]): 语音段列表
            time_threshold_ms (int): 两个语音段之间的最大时间间隔阈值，单位为毫秒，默认60000ms（60秒）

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
            # 检查是否为同一说话人
            same_speaker = (current_segment.speaker == next_segment.speaker and
                            current_segment.speaker is not None)

            # 检查当前段落是否以逗号结尾（表示句子未完成）
            current_ends_with_comma = (current_segment.punc_text and
                                       current_segment.punc_text.strip().endswith('，'))
            
            time_diff = next_segment.start_ms - current_segment.end_ms

            # 合并条件：
            # 1. 同一说话人且时间间隔小于阈值
            # 2. 同一说话人且当前段以逗号结尾（不管时间间隔多长，保证段落完整性）
            should_merge = (same_speaker and
                            (time_diff < time_threshold_ms or current_ends_with_comma))

            if should_merge:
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
    def _finalize_segment_punctuation(segments: List['SpeechSegment']) -> List['SpeechSegment']:
        """
        处理语音段列表，将以逗号结尾的句子末尾替换为句号。

        参数:
            segments (List[SpeechSegment]): 需要处理的语音段列表。

        返回:
            List[SpeechSegment]: 处理了结尾标点后的语音段列表。
        """
        for segment in segments:
            # 检查punc_text是否存在，并去除首尾空格后判断是否以'，'结尾
            if segment.punc_text and segment.punc_text.strip().endswith('，'):
                # 移除字符串末尾的空格，再移除末尾的逗号，最后加上句号
                segment.punc_text = segment.punc_text.strip()[:-1] + '。'
        return segments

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

        # 合并相邻的语音段
        speech_segments = SpeechSegment._merge_adjacent_segments(speech_segments, 600)

        # 修正结尾标点
        speech_segments = SpeechSegment._finalize_segment_punctuation(speech_segments)

        # 确保输出目录存在
        output_dir_path.mkdir(parents=True, exist_ok=True)

        # 写入合并文件
        transcript_file = output_dir_path / f"{audio_name}_transcript.txt"
        with open(transcript_file, 'w', encoding='utf-8') as f:
            for segment in speech_segments:
                # 使用正常的时间格式
                start_time = AudioUtil.ms_to_timecode(segment.start_ms)

                f.write(f"S{segment.speaker}   {start_time}\n")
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

        # 合并相邻的语音段
        speech_segments = SpeechSegment._merge_adjacent_segments(speech_segments)

        # 修正结尾标点
        speech_segments = SpeechSegment._finalize_segment_punctuation(speech_segments)

        # 确保输出目录存在
        output_dir_path.mkdir(parents=True, exist_ok=True)

        # 写入AI优化的文件
        ai_transcript_file = output_dir_path / f"{audio_name}_ai_optimized.txt"
        with open(ai_transcript_file, 'w', encoding='utf-8') as f:
            for segment in speech_segments:
                # 使用发言人ID，如果没有就用"未知"
                speaker_id = segment.speaker if segment.speaker is not None else "未知"

                # 使用紧凑的时间格式
                start_time = AudioUtil.ms_to_compact_timecode(segment.start_ms)

                # AI优化格式：[时间]Speaker：说话内容（这里使用"Speaker"替代"说话人"，可节约一个Token）
                f.write(f"[{start_time}]S{speaker_id}：{segment.punc_text}\n")

        print(f"已生成AI优化转写文件：{ai_transcript_file}")
