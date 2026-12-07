package com.example.voucher.config;

import com.example.voucher.common.enums.TargetSystem;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * 下游平台的连接配置，对应配置文件里 voucher.platform 开头的内容，按账套编码区分。
 *
 * <p>下游的接口地址和鉴权信息不进数据库，只放在应用程序配置文件里。
 *
 * @param books 每个账套一条连接配置
 */
@ConfigurationProperties(prefix = "voucher.platform")
public record DownstreamProperties(List<Book> books) {

    public DownstreamProperties {
        books = books == null ? new ArrayList<>() : books;
    }

    /**
     * 一个账套的下游连接配置。
     *
     * @param bookCode         账套编码，即下游系统里的账套编码
     * @param platform         下游平台
     * @param baseUrl          下游接口地址，MOCK 类型不需要
     * @param connectTimeoutMs 建立连接的超时时间，单位毫秒
     * @param readTimeoutMs    等待响应的超时时间，单位毫秒
     * @param auth             鉴权信息，MOCK 类型不需要
     */
    public record Book(String bookCode, TargetSystem platform, String baseUrl,
                       Long connectTimeoutMs, Long readTimeoutMs, Auth auth) {

        /**
         * 下游接口的登录账号。密码通过环境变量引用，不写进配置文件。
         */
        public record Auth(String user, String password) {
        }
    }
}
