import type { AgentTool } from "@earendil-works/pi-agent-core";
type P = any;
export type ToolExec = (id: string, params: P) => Promise<import("@earendil-works/pi-agent-core").AgentToolResult>;
export function asTools(tools: Array<Omit<AgentTool, "execute"> & { execute: ToolExec }>): AgentTool[] {
  return tools as unknown as AgentTool[];
}
