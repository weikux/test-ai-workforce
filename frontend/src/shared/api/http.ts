import axios from "axios";

/** 统一 HTTP 客户端占位，后续业务 api 切片复用 */
export const http = axios.create({
  baseURL: "/api",
  timeout: 30_000,
});
