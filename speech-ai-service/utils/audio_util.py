import ffmpeg


class AudioUtil:
    """
    音频工具类，封装常用的音频处理操作
    """

    @staticmethod
    def convert_to_wav(audio_file):
        """
        将音频文件转换为WAV格式字节流

        参数:
            audio_file (str): 输入音频文件路径

        返回:
            bytes: 音频字节数据

        异常:
            Exception: 当ffmpeg处理失败时抛出
        """
        try:
            print(f"ffmpeg开始处理音频文件: {audio_file}")

            # 使用ffmpeg的智能处理：
            # - 如果输入已经是WAV/PCM_S16LE/16kHz/单声道，ffmpeg会自动检测并快速处理
            # - 否则进行必要的转换
            # 设置vn=None来禁用视频流，只处理音频
            audio_bytes, stderr = (
                ffmpeg.input(audio_file, threads=0)
                .output("-",
                        format="wav",  # 输出WAV格式
                        acodec="pcm_s16le",  # PCM 16位编码
                        ac=1,  # 单声道
                        ar=16000,  # 16kHz采样率
                        vn=None)  # 不处理视频流
                .run(cmd=["ffmpeg", "-nostdin"],
                     capture_stdout=True,
                     capture_stderr=True)
            )

            # 记录处理信息（用于调试）
            if stderr:
                stderr_text = stderr.decode('utf-8', errors='replace')
                print(f"ffmpeg处理信息: {stderr_text}")

            print(f"ffmpeg音频处理完成，输出大小: {len(audio_bytes)} bytes")
            return audio_bytes

        except ffmpeg.Error as e:
            # ffmpeg执行错误
            stderr = e.stderr.decode('utf-8', errors='replace') if hasattr(e, 'stderr') else "未知错误"
            raise Exception(f"音频转换失败: {stderr}")

        except Exception as e:
            # 其他异常
            raise Exception(f"音频转换过程发生错误: {str(e)}")

    @staticmethod
    def ms_to_samples(ms, sample_rate):
        """
        将毫秒转换为采样点数

        参数:
            ms (int): 毫秒数
            sample_rate (int): 采样率，默认16000Hz

        返回:
            int: 采样点数
        """
        if ms is None or sample_rate is None:
            raise ValueError("ms 和 sample_rate 不能为空")
        return int(ms / 1000 * sample_rate)

    @staticmethod
    def samples_to_ms(samples, sample_rate):
        """
        将采样点数转换为毫秒

        参数:
            samples (int): 采样点数
            sample_rate (int): 采样率，默认16000Hz

        返回:
            int: 毫秒数
        """
        if samples is None or sample_rate is None:
            raise ValueError("samples 和 sample_rate 不能为空")
        return int(samples / sample_rate * 1000)

    @staticmethod
    def ms_to_timecode(milliseconds, include_milliseconds: bool = False):
        """
        将毫秒时间转换为时间码字符串

        参数:
            milliseconds (int): 毫秒时间戳
            include_milliseconds (bool, optional): 控制返回的时间码字符串是否包含毫秒值。
                                                   默认为 False，不包含。
        返回:
            str: 时间码字符串，格式为 "HH:MM:SS.mmm"
        """
        if milliseconds is None:
            return None

        hours = milliseconds // 3600000
        minutes = (milliseconds % 3600000) // 60000
        seconds = (milliseconds % 60000) // 1000

        if include_milliseconds:
            ms = milliseconds % 1000
            return f"{hours:02}:{minutes:02}:{seconds:02}.{ms:03d}"

        return f"{hours:02d}:{minutes:02d}:{seconds:02d}"

    @staticmethod
    def ms_to_compact_timecode(milliseconds):
        """
        将毫秒转换为紧凑的时间格式m:s

        参数:
            milliseconds (int): 毫秒时间戳

        返回:
            str: 统一返回"m:s"格式，不补充前导零
        """
        total_seconds = milliseconds // 1000
        minutes = total_seconds // 60
        seconds = total_seconds % 60

        return f"{minutes}:{seconds}"
