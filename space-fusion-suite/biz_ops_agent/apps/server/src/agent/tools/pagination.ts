import { postBizJson, type CommonResponse } from "../../biz/client.js";
import type { AppConfig } from "../../config.js";
import { assertBizOk, cleanJson, type PageInfo } from "./shared.js";

const DEFAULT_PAGE_SIZE = 200;

/** 单次翻页的上限：防止异常分页元数据导致无限循环。 */
const MAX_PAGES = 100;

export type AllPagesResult<T> = {
  records: T[];
  total: number;
  pagesFetched: number;
  /** 命中翻页上限仍未取完——统计口径必须向用户明示，不能当作全量。 */
  truncated: boolean;
  fetchedAt: string;
};

/**
 * 全量翻页。
 *
 * - 用循环 push 代替 `push(...arr)`：大数组展开会撞 V8 参数上限（>10 万即抛 RangeError）。
 * - 结果显式带上 truncated：翻页被截断时统计值不完整，必须让模型知道。
 */
export async function fetchAllPages<T>(
  config: AppConfig,
  token: string,
  path: string,
  baseBody: Record<string, unknown>,
  options?: { pageSize?: number; maxPages?: number },
): Promise<AllPagesResult<T>> {
  const pageSize = options?.pageSize ?? DEFAULT_PAGE_SIZE;
  const maxPages = options?.maxPages ?? MAX_PAGES;
  const records: T[] = [];
  let current = 1;
  let total = 0;
  let pages = 1;
  let truncated = false;

  while (current <= maxPages) {
    const res = await postBizJson<PageInfo<T>>(config, token, path, {
      ...baseBody,
      size: pageSize,
      current,
    });
    const info = assertBizOk(res, path);
    const pageRecords = cleanJson(info.records ?? []);
    for (const record of pageRecords) records.push(record);

    total = Number(info.total ?? records.length);
    pages = Number(info.pages ?? 1);
    if (!pageRecords.length) break;
    if (current >= pages) break;
    current += 1;
  }

  // 仍有剩余页但已达翻页上限：结果不完整，必须标记
  if (current >= maxPages && current < pages) truncated = true;

  return {
    records,
    total,
    pagesFetched: current,
    truncated,
    fetchedAt: new Date().toISOString(),
  };
}

export async function fetchOnePage<T>(
  config: AppConfig,
  token: string,
  path: string,
  body: Record<string, unknown>,
): Promise<{ records: T[]; total: number; fetchedAt: string }> {
  const res = await postBizJson<PageInfo<T>>(config, token, path, body);
  const info = assertBizOk(res, path);
  return {
    records: cleanJson(info.records ?? []),
    total: Number(info.total ?? 0),
    fetchedAt: new Date().toISOString(),
  };
}

export async function postDetail<T>(
  config: AppConfig,
  token: string,
  path: string,
  body: Record<string, unknown>,
): Promise<{ data: T; fetchedAt: string }> {
  const res: CommonResponse<T> = await postBizJson<T>(config, token, path, body);
  return {
    data: cleanJson(assertBizOk(res, path)),
    fetchedAt: new Date().toISOString(),
  };
}
