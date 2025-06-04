import re


class StringUtil:
    """字符串处理工具类"""

    @staticmethod
    def remove_repeated_chinese_chars(text: str) -> str:
        """
        移除文本中的重复中文字符
        
        Args:
            text (str): 输入文本
            
        Returns:
            str: 去除重复中文字符后的文本
        """
        # ([\u4e00-\u9fff]) 匹配一个中文字符，\1+ 匹配其后面连续的相同中文字符
        return re.sub(r'([\u4e00-\u9fff])\1+', r'\1', text)
