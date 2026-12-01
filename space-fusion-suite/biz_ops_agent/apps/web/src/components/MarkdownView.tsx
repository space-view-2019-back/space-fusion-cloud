import ReactMarkdown from "react-markdown";
import remarkGfm from "remark-gfm";
import { memo } from "react";

type Props = {
  content: string;
  className?: string;
};

/**
 * 助手回复以 Markdown 为主渲染（GFM：表格/任务列表/删除线等）。
 *
 * 用 memo 包裹：一次流式更新只影响当前这条消息，
 * 其它轮次的 Markdown 不会被重新解析（多轮会话下这是主要的重绘开销）。
 */
export const MarkdownView = memo(function MarkdownView({
  content,
  className,
}: Props) {
  if (!content) return null;

  return (
    <div className={className ? `md-body ${className}` : "md-body"}>
      <ReactMarkdown
        remarkPlugins={[remarkGfm]}
        components={{
          a: ({ href, children }) => (
            <a href={href} target="_blank" rel="noreferrer noopener">
              {children}
            </a>
          ),
        }}
      >
        {content}
      </ReactMarkdown>
    </div>
  );
});
