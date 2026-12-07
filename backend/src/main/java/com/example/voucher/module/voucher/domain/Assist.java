package com.example.voucher.module.voucher.domain;

/**
 * 一项辅助核算。
 *
 * @param type 辅助核算类型
 * @param code 编码
 * @param name 名称
 */
public record Assist(String type, String code, String name) {
}
