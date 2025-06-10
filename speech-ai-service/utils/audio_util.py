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
            # 运行ffmpeg命令
            audio_bytes, stderr = (
                ffmpeg.input(audio_file, threads=0)
                .output("-", format="wav", acodec="pcm_s16le", ac=1, ar=16000)
                .run(cmd=["ffmpeg", "-nostdin"], capture_stdout=True, capture_stderr=True)
            )

            # stderr只用于调试，不用于判断是否出错
            if stderr:
                print(f"ffmpeg输出信息: {stderr.decode('utf-8', errors='replace')}")

            return audio_bytes

        except ffmpeg.Error as e:
            # 只有在捕获到ffmpeg.Error异常时才认为处理失败
            stderr = e.stderr.decode('utf-8', errors='replace') if hasattr(e, 'stderr') else "未知错误"
            raise Exception(f"音频转换失败: {stderr}")

        except Exception as e:
            # 捕获其他可能的异常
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
