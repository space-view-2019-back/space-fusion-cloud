export type SseEvent =
  | { type: "text"; content: string }
  | { type: "toolCall"; name: string; status: "start" | "end"; toolCallId?: string }
  | { type: "done" }
  | { type: "error"; message: string }
  | {
      type: "limitReached";
      message: string;
      maxToolRoundtrips: number;
    };
