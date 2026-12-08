package com.example.voucher.config;

import com.example.voucher.common.context.TenantContext;
import com.example.voucher.common.exception.BizException;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.cache.CacheKey;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.mapping.SqlCommandType;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.ResultHandler;
import org.apache.ibatis.session.RowBounds;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 租户拦截器的单元测试。不连接数据库，只检查拦截器传给执行器的、改写后的 SQL。
 */
class TenantInterceptorTest {

    /** 测试用的映射接口，只用来生成 MappedStatement */
    public interface BookMapper {

        @Select("SELECT id, book_code FROM acct_book WHERE book_code = #{bookCode}")
        List<Map<String, Object>> selectByCode(@Param("bookCode") String bookCode);

        @Select("SELECT b.id FROM acct_book b JOIN vch v ON v.acct_book_id = b.id")
        List<Map<String, Object>> selectWithJoin();

        @Select("SELECT id FROM tenant")
        List<Map<String, Object>> selectTenant();

        @Select("SELECT id FROM acct_book WHERE book_code = #{bookCode} LIMIT #{limit}")
        List<Map<String, Object>> selectWithLimit(@Param("bookCode") String bookCode,
                                                  @Param("limit") int limit);

        @Update("UPDATE acct_book SET book_name = #{bookName} WHERE book_code = #{bookCode}")
        int updateName(@Param("bookName") String bookName, @Param("bookCode") String bookCode);

        @Delete("DELETE FROM acct_book")
        int deleteAll();
    }

    private final TenantInterceptor interceptor = new TenantInterceptor();
    private Configuration configuration;
    private Executor executor;

    @BeforeEach
    void setUp() throws Exception {
        configuration = new Configuration();
        configuration.addMapper(BookMapper.class);
        executor = mock(Executor.class);
        when(executor.update(any(), any())).thenReturn(1);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void selectAppendsTenantCondition() throws Throwable {
        TenantContext.set(7L, 1L);

        intercept("selectByCode");

        BoundSql rewritten = rewrittenBoundSql("selectByCode");
        assertThat(rewritten.getSql())
                .contains("book_code = ?")
                .endsWith("AND acct_book.tenant_id = ?");
        assertThat(rewritten.getAdditionalParameter("__tenantId")).isEqualTo(7L);
        // 追加的租户参数登记在参数列表的最后
        assertThat(rewritten.getParameterMappings()).hasSize(2);
        assertThat(rewritten.getParameterMappings().get(1).getProperty()).isEqualTo("__tenantId");
    }

    @Test
    void joinAppendsTenantConditionToEveryBusinessTable() throws Throwable {
        TenantContext.set(7L, 1L);

        intercept("selectWithJoin");

        String sql = rewrittenBoundSql("selectWithJoin").getSql();
        assertThat(sql).contains("b.tenant_id = ?");
        assertThat(sql).contains("v.tenant_id = ?");
    }

    @Test
    void tenantParameterStaysBeforeTrailingLimitParameter() throws Throwable {
        TenantContext.set(7L, 1L);

        intercept("selectWithLimit");

        BoundSql rewritten = rewrittenBoundSql("selectWithLimit");
        assertThat(rewritten.getSql()).endsWith("LIMIT ?");
        assertThat(rewritten.getParameterMappings())
                .extracting(mapping -> mapping.getProperty())
                .containsExactly("bookCode", "__tenantId", "limit");
    }

    @Test
    void tenantTableSkipsTenantCondition() throws Throwable {
        TenantContext.set(7L, 1L);

        intercept("selectTenant");

        assertThat(rewrittenBoundSql("selectTenant").getSql()).doesNotContain("tenant_id");
    }

    @Test
    void updateAppendsTenantCondition() throws Throwable {
        TenantContext.set(7L, 1L);

        intercept("updateName");

        BoundSql rewritten = rewrittenBoundSql("updateName");
        assertThat(rewritten.getSql())
                .contains("book_name = ?")
                .contains("book_code = ?")
                .endsWith("AND acct_book.tenant_id = ?");
        assertThat(rewritten.getParameterMappings())
                .extracting(mapping -> mapping.getProperty())
                .containsExactly("bookName", "bookCode", "__tenantId");
    }

    @Test
    void deleteWithoutConditionGetsTenantCondition() throws Throwable {
        TenantContext.set(7L, 1L);

        intercept("deleteAll");

        assertThat(rewrittenBoundSql("deleteAll").getSql())
                .isEqualTo("DELETE FROM acct_book WHERE acct_book.tenant_id = ?");
    }

    @Test
    void missingTenantWithoutSkipRejected() throws Throwable {
        TenantContext.set(null, 1L);

        assertThatThrownBy(() -> interceptor.intercept(invocation("selectByCode")))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("没有设置租户");
    }

    @Test
    void skipTenantKeepsOriginalStatement() throws Throwable {
        TenantContext.runWithoutTenant(() -> {
            intercept("selectByCode");
            return null;
        });

        assertThat(rewrittenBoundSql("selectByCode").getSql())
                .isEqualTo("SELECT id, book_code FROM acct_book WHERE book_code = ?");
    }

    /** 让拦截器处理一条语句，执行器是模拟对象，不会真的访问数据库 */
    private void intercept(String statementId) {
        try {
            interceptor.intercept(invocation(statementId));
        } catch (Throwable e) {
            throw new RuntimeException(e);
        }
    }

    private Invocation invocation(String statementId) throws Exception {
        MappedStatement ms = mappedStatement(statementId);
        if (ms.getSqlCommandType() == SqlCommandType.SELECT) {
            return new Invocation(executor, Executor.class.getMethod("query",
                    MappedStatement.class, Object.class, RowBounds.class, ResultHandler.class),
                    new Object[]{ms, null, RowBounds.DEFAULT, Executor.NO_RESULT_HANDLER});
        }
        return new Invocation(executor, Executor.class.getMethod("update", MappedStatement.class, Object.class),
                new Object[]{ms, null});
    }

    private MappedStatement mappedStatement(String statementId) {
        return configuration.getMappedStatement(BookMapper.class.getName() + "." + statementId);
    }

    /** 取出拦截器传给执行器的、改写后的 SQL */
    private BoundSql rewrittenBoundSql(String statementId) throws Exception {
        ArgumentCaptor<MappedStatement> captor = ArgumentCaptor.forClass(MappedStatement.class);
        if (mappedStatement(statementId).getSqlCommandType() == SqlCommandType.SELECT) {
            verify(executor).query(captor.capture(), any(), any(), any());
        } else {
            verify(executor).update(captor.capture(), any());
        }
        return captor.getValue().getBoundSql(null);
    }
}
