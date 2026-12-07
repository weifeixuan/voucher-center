/** 后端统一返回结构，对应后端的 ApiResponse */
export interface ApiResponse<T> {
  /** 结果码，成功时为 OK */
  code: string;
  /** 说明文字，出错时写明原因 */
  message: string;
  /** 业务数据，出错时为 null */
  data: T;
}
