package com.example.voucher.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * 下游平台的连接配置，对应配置文件里 voucher.platform 开头的内容，按账套编码区分。
 *
 * <p>下游的接口地址、鉴权信息和重试策略不进数据库，只放在应用程序配置文件里。
 * 平台类型以数据库 {@code acct_book.target_system} 为准，这里不重复。
 *
 * @param books              每个账套一条连接配置
 * @param defaultRetryPolicy 应用默认重试策略
 */
@ConfigurationProperties(prefix = "voucher.platform")
public record DownstreamProperties(List<Book> books, Book.RetryPolicy defaultRetryPolicy) {

    public DownstreamProperties {
        books = books == null ? new ArrayList<>() : books;
    }

    /**
     * 一个账套的下游连接配置。
     *
     * @param bookCode         账套编码，即下游系统里的账套编码
     * @param baseUrl          下游接口地址
     * @param connectTimeoutMs 建立连接的超时时间，单位毫秒
     * @param readTimeoutMs    等待响应的超时时间，单位毫秒
     * @param auth             鉴权信息
     * @param retryPolicy      推送重试策略，为空时用应用默认策略
     */
    public record Book(String bookCode, String baseUrl,
                       Long connectTimeoutMs, Long readTimeoutMs, Auth auth, RetryPolicy retryPolicy) {

        /**
         * 下游接口的登录账号。密码通过环境变量引用，不写进配置文件。
         */
        public record Auth(String user, String password) {
        }

        /**
         * 推送重试策略。
         *
         * @param maxRetry  最多重试次数
         * @param intervals 每次重试的间隔，单位秒
         */
        public record RetryPolicy(Integer maxRetry, List<Integer> intervals) {
        }
    }
}
