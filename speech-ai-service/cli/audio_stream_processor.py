import threading
import time
from pathlib import Path

import numpy as np
import yaml

with open(Path(__file__).parent.parent.absolute() / "config.yaml", 'r', encoding='utf-8') as f:
    config = yaml.safe_load(f)

from models import SpeechSegment
from utils import get_hotwords
from utils.audio_util import AudioUtil
from object_factory import get_model_pool_manager

# VAD配置
VAD_CHUNK_SIZE_MS = RECORD_CHUNK_SIZE_MS = config['streaming']['record_chunk_size_ms']  # 录音块大小(毫秒)
SAMPLE_RATE = config['streaming']['sample_rate']  # 采样率


class RealtimeAudioStreamingCache:
    """实时音频流缓存类，使用list管理音频数据"""

    def __init__(self):
        """
        初始化实时音频缓存
        """
        self.sample_rate = SAMPLE_RATE

        # 使用list存储音频数据
        self.audio_data = []  # 存储音频样本
        self.total_samples_written = 0  # 总共写入的样本数
        self.cache_start_time_ms = 0  # 缓存数据起始点（毫秒，绝对时间）

        self.lock = threading.RLock()

        print("音频缓存初始化完成")

    def add_audio_chunk(self, audio_chunk: np.ndarray):
        """
        添加音频块到缓存
        
        参数:
            audio_chunk: 音频数据
        """
        if len(audio_chunk) == 0:
            return

        with self.lock:
            # 将音频数据添加到list
            self.audio_data.extend(audio_chunk)
            self.total_samples_written += len(audio_chunk)

    def get_audio_range(self, start_ms: int, end_ms: int) -> np.ndarray:
        """
        获取指定时间范围的音频数据
        
        参数:
            start_ms: 开始时间戳(毫秒)
            end_ms: 结束时间戳(毫秒)，如果为None则到当前最新时间
            
        返回:
            指定时间范围的音频数据
        """
        with self.lock:
            current_time_ms = self.get_latest_time_ms()

            if start_ms is None or end_ms is None:
                print(f"[缓存警告] 请求时间范围 [{start_ms}-{end_ms}]ms 错误，开始时间或结束时间为空！")
                return np.array([], dtype=np.float32)

            if start_ms > end_ms:
                print(f"[缓存警告] 请求时间范围 [{start_ms}-{end_ms}]ms 错误，开始时间大于结束时间！")
                return np.array([], dtype=np.float32)

            # 检查时间范围是否在缓存范围内
            if start_ms < self.cache_start_time_ms or end_ms > current_time_ms:
                print(
                    f"[缓存警告] 请求时间范围 [{start_ms}-{end_ms}]ms 超出缓存范围 [{self.cache_start_time_ms}-{current_time_ms}]ms")
                return np.array([], dtype=np.float32)

            # 转换时间为相对于缓存开始的样本索引
            start_sample = AudioUtil.ms_to_samples(start_ms - self.cache_start_time_ms, self.sample_rate)
            end_sample = AudioUtil.ms_to_samples(end_ms - self.cache_start_time_ms, self.sample_rate)

            # 从list中获取数据
            return np.array(self.audio_data[start_sample:end_sample], dtype=np.float32)

    def get_vad_audio(self, current_vad_time_ms: int, vad_chunk_duration_ms: int, is_final: bool = False):
        """
        获取VAD处理的音频数据
        
        参数:
            current_vad_time_ms: 当前VAD处理的时间戳(毫秒)
            vad_chunk_duration_ms: VAD处理块大小(毫秒)
            is_final: 是否为最终处理
        """
        with self.lock:
            current_time_ms = self.get_latest_time_ms()
            vad_end_time_ms = current_vad_time_ms + vad_chunk_duration_ms

            # 如果是最终处理，返回剩余的所有音频数据
            if is_final:
                if current_vad_time_ms < current_time_ms:
                    return self.get_audio_range(current_vad_time_ms, current_time_ms)
                else:
                    return np.array([], dtype=np.float32)

            # 正常处理：检查是否有足够的音频数据
            if vad_end_time_ms > current_time_ms:
                return None  # 数据不足，等待更多音频数据

            return self.get_audio_range(current_vad_time_ms, vad_end_time_ms)

    def get_latest_time_ms(self) -> int:
        """获取缓存中最新的时间戳"""
        with self.lock:
            return AudioUtil.samples_to_ms(self.total_samples_written, self.sample_rate)

    def trim_audio_before(self, time_ms: int):
        """
        删除指定时间之前的音频数据
        
        参数:
            time_ms: 要删除的音频数据的结束时间戳(毫秒)
        """
        with self.lock:
            if time_ms <= self.cache_start_time_ms:
                return  # 没有需要删除的数据

            current_time_ms = self.get_latest_time_ms()
            if time_ms >= current_time_ms:
                # 删除所有数据
                self.audio_data.clear()
                self.cache_start_time_ms = current_time_ms
                return

            # 计算要删除的样本数
            samples_to_remove = AudioUtil.ms_to_samples(time_ms - self.cache_start_time_ms, self.sample_rate)
            samples_to_remove = min(samples_to_remove, len(self.audio_data))

            if samples_to_remove > 0:
                # 删除前面的数据
                removed_duration_ms = AudioUtil.samples_to_ms(samples_to_remove, self.sample_rate)
                del self.audio_data[:samples_to_remove]
                # 更新起始时间
                self.cache_start_time_ms = time_ms
                print(f"[缓存清理] 删除了 {samples_to_remove} 个样本，约 {removed_duration_ms:.1f}ms 的音频数据")
                print("=" * 60)


class RealtimeStreamingProcessor:
    """实时流式音频处理器，专注于VAD处理和语音段管理，ASR处理在SpeechSegment中进行"""

    def __init__(self):
        """
        初始化流式音频处理器
        """
        self.stop_event = threading.Event()

        # 线程状态
        self.vad_thread = None

        # 获取对象池管理器
        self.pool_manager = get_model_pool_manager()

        # 获取热词
        self.hotwords = get_hotwords()

        # 模型实例（在start_processing时获取，结束时归还）
        self.vad_pooled_object = None
        self.asr_pooled_object = None
        self.asr_streaming_pooled_object = None
        self.punc_pooled_object = None
        self.vad_model = None
        self.asr_model = None
        self.asr_streaming_model = None
        self.punc_model = None

        # 音频缓存
        self.audio_cache = RealtimeAudioStreamingCache()

        # VAD处理状态
        self.vad_processed_time_ms = 0  # VAD已处理到的时间位置
        self.input_finished = False  # 音频输入是否结束标志

        # 当前语音段管理
        self.current_speech_segment = None
        self.completed_segments = []  # 完成的语音段列表
        self.segment_lock = threading.Lock()  # 用于同步访问语音段

        # 音频处理状态
        self.asr_streaming_cache = {}  # ASR流式缓存

        print("流式音频处理器初始化完成")

    def start_processing(self):
        """
        启动音频处理流程，创建并启动VAD处理线程
        音频数据需要通过add_audio_chunk方法从外部提供
        ASR处理在SpeechSegment中自动进行
            
        返回:
            dict: 处理结果
        """
        print("启动流式音频处理流程...")

        # 始终重置历史记录
        self.reset_text()

        # 重置 stop_event 以便复用
        self.stop_event.clear()

        # 重置VAD处理状态
        self.vad_processed_time_ms = 0

        # 重置状态
        self.asr_streaming_cache = {}

        # 从对象池获取所有需要的模型
        self._borrow_all_models()

        # 创建并启动VAD处理线程
        self.vad_thread = threading.Thread(
            target=self._vad_processing_thread,
            daemon=True
        )

        # 启动VAD线程
        self.vad_thread.start()

        print("VAD处理线程已启动")
        print("=" * 50)
        print("实时转写已开始，等待音频数据输入...")
        print("-" * 50)

        return True

    def add_audio_chunk(self, audio_chunk: np.ndarray):
        """
        添加音频块到缓存，供VAD线程消费
        
        参数:
            audio_chunk (np.ndarray): 音频块数据，float32类型，归一化到[-1, 1]范围
        """
        if not self.stop_event.is_set():
            self.audio_cache.add_audio_chunk(audio_chunk)

    def wait_for_completion(self):
        """
        等待所有处理完成并返回最终结果
        
        返回:
            dict: 处理结果
        """
        # 主线程等待用户中断或处理完成
        while not self.stop_event.is_set():
            time.sleep(0.1)

        # 等待VAD线程结束
        if self.vad_thread and self.vad_thread.is_alive():
            self.vad_thread.join(timeout=2)

        # 显示最终结果
        with self.segment_lock:
            final_text = " ".join([seg.punc_text or seg.asr_text for seg in self.completed_segments]).strip()

        print("\n" + "=" * 50)
        print("实时转写结束")
        print("=" * 50)
        if final_text:
            print(f"\n最终转写结果:\n{final_text}")
        else:
            print("\n未检测到有效语音内容")

        # 归还所有模型到对象池
        self._return_all_models()

        # 返回处理结果
        return {
            "text": final_text,
            "segments": self.completed_segments
        }

    def stop(self):
        """立即停止所有处理线程"""
        self.stop_event.set()

    def _borrow_all_models(self):
        """从对象池获取所有需要的模型"""
        try:
            print("从对象池获取模型...")
            self.vad_pooled_object = self.pool_manager.get_vad_model()
            self.vad_model = self.vad_pooled_object.use()

            self.asr_pooled_object = self.pool_manager.get_asr_model()
            self.asr_model = self.asr_pooled_object.use()

            self.asr_streaming_pooled_object = self.pool_manager.get_asr_streaming_model()
            self.asr_streaming_model = self.asr_streaming_pooled_object.use()

            self.punc_pooled_object = self.pool_manager.get_punc_model()
            self.punc_model = self.punc_pooled_object.use()

            print("所有模型获取成功")
        except Exception as e:
            print(f"获取模型失败: {e}")
            self._return_all_models()
            raise

    def _return_all_models(self):
        """归还所有模型到对象池"""
        try:
            if self.vad_pooled_object is not None:
                self.pool_manager.return_vad_model(self.vad_pooled_object)
                self.vad_pooled_object = None
                self.vad_model = None

            if self.asr_pooled_object is not None:
                self.pool_manager.return_asr_model(self.asr_pooled_object)
                self.asr_pooled_object = None
                self.asr_model = None

            if self.asr_streaming_pooled_object is not None:
                self.pool_manager.return_asr_streaming_model(self.asr_streaming_pooled_object)
                self.asr_streaming_pooled_object = None
                self.asr_streaming_model = None

            if self.punc_pooled_object is not None:
                self.pool_manager.return_punc_model(self.punc_pooled_object)
                self.punc_pooled_object = None
                self.punc_model = None

            print("所有模型已归还到对象池")
        except Exception as e:
            print(f"归还模型异常: {e}")

    def _vad_processing_thread(self):
        """VAD处理线程，直接从音频缓存中获取数据进行处理"""
        print("VAD处理线程启动")
        vad_cache = {}  # 为当前会话初始化VAD缓存

        # 从配置获取VAD处理块大小
        vad_chunk_duration_ms = VAD_CHUNK_SIZE_MS

        # 计算连续无数据的阈值次数
        sleep_time_ms = 200
        no_data_threshold = 2000 // sleep_time_ms
        consecutive_no_data_count = 0

        while True:
            should_sleep = True
            try:
                # 尝试从缓存获取VAD音频数据
                vad_audio = self.audio_cache.get_vad_audio(
                    self.vad_processed_time_ms,
                    vad_chunk_duration_ms,
                    is_final=False
                )

                if vad_audio is not None and len(vad_audio) > 0:
                    # 获取到VAD数据，正常处理
                    self._process_vad_input(vad_audio, vad_cache, is_final=False)
                    # 重置无数据计数器
                    consecutive_no_data_count = 0
                    # 有数据时不sleep，立即处理下一块
                    should_sleep = False
                else:
                    # 没有足够的音频数据，累计次数
                    consecutive_no_data_count += 1

                    # 如果连续无数据次数达到阈值，疑似音频输入结束
                    if consecutive_no_data_count >= no_data_threshold:
                        # 使用is_final获取剩余VAD数据并完成本次VAD
                        remaining_audio = self.audio_cache.get_vad_audio(
                            self.vad_processed_time_ms,
                            vad_chunk_duration_ms,
                            is_final=True
                        )

                        if remaining_audio is not None and len(remaining_audio) > 0:
                            print(f"[VAD最终处理] 处理剩余音频数据: {len(remaining_audio)} 样本")
                            # 既然是最终数据，直接用is_final=True处理
                            self._process_vad_input(remaining_audio, vad_cache, is_final=True)
                        elif self.current_speech_segment is not None:
                            # 没有剩余音频数据，但有活跃语音段时，发送空数据作为结束信号
                            print(f"[VAD最终处理] 没有剩余音频数据，但存在活跃语音段，发送结束信号")
                            self._process_vad_input(
                                np.array([], dtype=np.float32),
                                vad_cache,
                                is_final=True
                            )

                        # 完成当前语音段
                        self._finalize_current_speech_segment()

                        # 判断是否需要结束循环
                        if self.stop_event.is_set():
                            break

                        # 重置计数器，继续等待新的音频输入
                        consecutive_no_data_count = 0

            except Exception as e:
                print(f"\nVAD处理线程异常: {e}")
            finally:
                # 统一的时间控制：只有在需要等待时才sleep
                if should_sleep:
                    time.sleep(sleep_time_ms / 1000.0)

        print("\nVAD处理线程结束")

    def _process_vad_input(self, audio_input: np.ndarray, vad_cache: dict, is_final: bool):
        """
        使用VAD处理给定的audio_input，检测语音段并管理SpeechSegment
        
        参数:
            audio_input: 输入音频数据
            vad_cache: VAD模型缓存
            is_final: 是否为最后一块音频
        """
        # 根据实际音频长度更新已处理时间
        if len(audio_input) > 0:
            actual_duration_ms = AudioUtil.samples_to_ms(len(audio_input), SAMPLE_RATE)
            self.vad_processed_time_ms += actual_duration_ms

        try:
            # 调用VAD模型进行语音检测
            vad_result = self.vad_model.generate(
                input=audio_input,
                cache=vad_cache,
                is_final=is_final,
                chunk_size=VAD_CHUNK_SIZE_MS
            )
        except Exception as e:
            print(f"\rVAD 模型生成错误: {e}", flush=True)
            return

        # 检查VAD结果并处理
        vad_events_detected = False
        if vad_result and isinstance(vad_result, list):
            result_dict = vad_result[0]
            if isinstance(result_dict, dict) and 'value' in result_dict:
                segments_ms = result_dict['value']
                if segments_ms:
                    vad_events_detected = True
                    # 处理每个检测到的语音段
                    for seg_ms in segments_ms:
                        abs_start_ms, abs_end_ms = seg_ms

                        # 处理四种VAD输出情况
                        if abs_start_ms >= 0 and abs_end_ms >= 0:
                            # 1. 完整语音段：开始->结束
                            duration_ms = abs_end_ms - abs_start_ms
                            start_time_srt = AudioUtil.ms_to_timecode(abs_start_ms)
                            end_time_srt = AudioUtil.ms_to_timecode(abs_end_ms)
                            print(
                                f"\r[VAD] 检测到完整语音段: {start_time_srt} - {end_time_srt} (时长: {duration_ms}ms)",
                                flush=True)

                            self._handle_speech_start(abs_start_ms)
                            self._handle_speech_end(abs_end_ms)

                        elif abs_start_ms >= 0 and abs_end_ms == -1:
                            # 2. 只有起始点：开始语音
                            self._handle_speech_start(abs_start_ms)
                            start_time_srt = AudioUtil.ms_to_timecode(abs_start_ms)
                            print(f"\r[VAD] 语音开始: {start_time_srt}", flush=True)

                        elif abs_start_ms == -1 and abs_end_ms >= 0:
                            # 3. 只有结束点：结束语音
                            self._handle_speech_end(abs_end_ms)
                            end_time_srt = AudioUtil.ms_to_timecode(abs_end_ms)
                            print(f"\r[VAD] 语音结束: {end_time_srt}", flush=True)

        # 如果没有VAD事件但有活跃语音段，持续拉取新音频
        if not vad_events_detected and self.current_speech_segment is not None:
            with self.segment_lock:
                self._update_current_speech_segment_audio()

    def _handle_speech_start(self, start_ms):
        """处理语音开始事件"""
        with self.segment_lock:
            # 如果之前有未完成的语音段，先完成它
            if self.current_speech_segment is not None:
                self._finalize_current_speech_segment()

            # 创建新的语音段
            self.current_speech_segment = SpeechSegment()
            self.current_speech_segment.set_start_time(start_ms)

            # 重置ASR流式缓存
            self.asr_streaming_cache = {}

            # 主动从缓存拉取从开始时间到当前的所有音频数据
            historical_audio = self.audio_cache.get_audio_range(start_ms, self.vad_processed_time_ms)
            if len(historical_audio) > 0:
                print(f"[语音段] 从缓存拉取历史音频数据: {len(historical_audio)} 样本")
                self.current_speech_segment.append_audio(
                    historical_audio,
                    asr_streaming_model=self.asr_streaming_model,
                    punc_model=self.punc_model,
                    asr_streaming_cache=self.asr_streaming_cache
                )

    def _handle_speech_end(self, end_ms):
        """处理语音结束事件"""
        with self.segment_lock:
            if self.current_speech_segment is not None:
                self.current_speech_segment.set_end_time(end_ms)

                # 拉取从当前音频时间到VAD结束时间的剩余音频数据
                current_audio_end_time = self.current_speech_segment.get_current_audio_end_time()

                if current_audio_end_time < end_ms:
                    remaining_audio = self.audio_cache.get_audio_range(current_audio_end_time, end_ms)
                    if len(remaining_audio) > 0:
                        print(f"[语音段] 拉取剩余音频数据: {len(remaining_audio)} 样本")
                        self.current_speech_segment.append_audio(
                            remaining_audio,
                            asr_streaming_model=self.asr_streaming_model,
                            punc_model=self.punc_model,
                            asr_streaming_cache=self.asr_streaming_cache
                        )

                # 触发最终ASR处理
                if len(self.current_speech_segment.audio) > 0:
                    self.current_speech_segment.finalize_transcription(
                        asr_streaming_model=self.asr_streaming_model,
                        punc_model=self.punc_model,
                        asr_streaming_cache=self.asr_streaming_cache,
                        asr_model=self.asr_model
                    )
                    print(f"[语音段] 语音结束，总音频长度: {len(self.current_speech_segment.audio)} 样本")
                else:
                    print(f"[语音段] 语音结束，但没有收集到音频数据")

                # 完成语音段
                self._finalize_current_speech_segment()

                # 清理缓存中end_ms之前的音频数据
                print(f"[缓存清理] 清理 {end_ms}ms 之前的音频数据")
                self.audio_cache.trim_audio_before(end_ms)
            else:
                print(f"[VAD警告] 收到语音结束信号，但没有活跃的语音段")

    def _update_current_speech_segment_audio(self):
        """更新当前语音段的音频数据，拉取新的音频"""
        if self.current_speech_segment is None:
            return

        # 获取当前语音段的音频结束时间
        current_audio_end_time = self.current_speech_segment.get_current_audio_end_time()

        # 获取缓存中的最新时间
        latest_time = self.vad_processed_time_ms

        # 如果有新音频可拉取
        if current_audio_end_time < latest_time:
            new_audio = self.audio_cache.get_audio_range(current_audio_end_time, latest_time)
            if len(new_audio) > 0:
                self.current_speech_segment.append_audio(
                    new_audio,
                    asr_streaming_model=self.asr_streaming_model,
                    punc_model=self.punc_model,
                    asr_streaming_cache=self.asr_streaming_cache
                )

    def _finalize_current_speech_segment(self):
        """完成当前语音段并添加到完成列表"""
        if self.current_speech_segment is None:
            return

        # 获取识别结果
        start_time_srt = AudioUtil.ms_to_timecode(self.current_speech_segment.start_ms)
        end_time_srt = AudioUtil.ms_to_timecode(self.current_speech_segment.end_ms)
        final_text = self.current_speech_segment.punc_text

        print(f"\n[语音段完成] 时间: {start_time_srt} - {end_time_srt}")
        print(f"[语音段完成] 最终文本: {final_text}")
        print("=" * 80)

        # 添加到完成列表
        self.completed_segments.append(self.current_speech_segment)

        # 清空当前语音段
        self.current_speech_segment = None

    # 添加重置识别结果的方法
    def reset_text(self):
        """重置累积的识别结果"""
        with self.segment_lock:
            self.completed_segments = []
            self.current_speech_segment = None
        self.asr_streaming_cache = {}
        return True
