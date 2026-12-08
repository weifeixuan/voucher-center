package com.example.voucher.config;

import com.example.voucher.common.context.TenantContext;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.delete.Delete;
import net.sf.jsqlparser.statement.select.Join;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.statement.update.Update;
import org.apache.ibatis.cache.CacheKey;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.mapping.ParameterMapping;
import org.apache.ibatis.mapping.SqlCommandType;
import org.apache.ibatis.mapping.SqlSource;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Plugin;
import org.apache.ibatis.plugin.Signature;
import org.apache.ibatis.reflection.MetaObject;
import org.apache.ibatis.reflection.SystemMetaObject;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.ResultHandler;
import org.apache.ibatis.session.RowBounds;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 租户拦截器：在执行查询、更新、删除语句之前，自动给业务表追加租户条件。
 *
 * <p>有了它，开发人员手写 SQL 时不需要每条都记得加租户条件，也不会因为漏写而
 * 泄露其他租户的数据。
 *
 * <p>规则：
 * <ul>
 *   <li>查询、更新、删除：对语句中每个带租户字段的表追加 {@code tenant_id = 当前租户}。</li>
 *   <li>新增：不做处理。新增语句必须自己把 {@link TenantContext#getTenantId()} 写进 tenant_id 字段。</li>
 *   <li>租户表本身没有租户字段，不做处理。</li>
 *   <li>当前线程既没有租户、也没有声明跳过租户条件时，直接拒绝执行。宁可报错，也不返回全部租户的数据。</li>
 * </ul>
 */
@Intercepts({
        @Signature(type = Executor.class, method = "query",
                args = {MappedStatement.class, Object.class, RowBounds.class, ResultHandler.class}),
        @Signature(type = Executor.class, method = "query",
                args = {MappedStatement.class, Object.class, RowBounds.class, ResultHandler.class,
                        CacheKey.class, BoundSql.class}),
        @Signature(type = Executor.class, method = "update",
                args = {MappedStatement.class, Object.class})
})
public class TenantInterceptor implements Interceptor {

    /** 租户字段名 */
    static final String TENANT_COLUMN = "tenant_id";
    /** 追加的租户条件在语句里使用的参数名 */
    static final String PARAM_NAME = "__tenantId";
    /** 解析 SQL 时先放一个字符串占位，改写完成后替换成 JDBC 的参数符号 */
    private static final String PARAM_PLACEHOLDER = "'__tenant_id_param__'";
    /** 没有租户字段的表 */
    private static final Set<String> TABLES_WITHOUT_TENANT = Set.of("tenant");

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        MappedStatement ms = (MappedStatement) invocation.getArgs()[0];
        SqlCommandType commandType = ms.getSqlCommandType();
        if (commandType != SqlCommandType.SELECT
                && commandType != SqlCommandType.UPDATE
                && commandType != SqlCommandType.DELETE) {
            return invocation.proceed();
        }
        Object parameter = invocation.getArgs()[1];
        boolean sixArgQuery = commandType == SqlCommandType.SELECT && invocation.getArgs().length == 6;
        BoundSql boundSql = sixArgQuery
                ? (BoundSql) invocation.getArgs()[5]
                : ms.getBoundSql(parameter);

        MappedStatement rewritten = rewrite(ms, boundSql);
        Executor executor = (Executor) invocation.getTarget();
        if (commandType == SqlCommandType.SELECT) {
            RowBounds rowBounds = (RowBounds) invocation.getArgs()[2];
            ResultHandler<?> resultHandler = (ResultHandler<?>) invocation.getArgs()[3];
            return executor.query(rewritten, parameter, rowBounds, resultHandler);
        }
        return executor.update(rewritten, parameter);
    }

    /**
     * 把租户条件加进语句。语句不需要处理时，返回原来的 MappedStatement。
     */
    private MappedStatement rewrite(MappedStatement ms, BoundSql boundSql) throws JSQLParserException {
        Statement statement = CCJSqlParserUtil.parse(boundSql.getSql());
        List<Table> tables = new ArrayList<>();
        if (statement instanceof Select select && select.getPlainSelect() != null) {
            collectTables(select.getPlainSelect(), tables);
        } else if (statement instanceof Update update) {
            tables.add(update.getTable());
        } else if (statement instanceof Delete delete) {
            tables.add(delete.getTable());
        } else {
            throw unsupported(boundSql.getSql());
        }

        List<Table> tenantTables = tables.stream()
                .filter(table -> !isTableWithoutTenant(table))
                .toList();
        if (tenantTables.isEmpty()) {
            return ms;
        }
        Long tenantId = TenantContext.getTenantId();
        if (tenantId == null && !TenantContext.isSkipTenant()
                && TenantContext.hasContext()) {
            throw new BizException(ErrorCode.TENANT_CONTEXT_MISSING,
                    "访问业务表时没有设置租户：" + boundSql.getSql());
        }
        if (tenantId == null) {
            // 明确声明了跳过租户条件：不追加条件，按原语句执行
            return ms;
        }

        String originalSql = statement.toString();
        String originalWhere = whereText(statement);
        int whereParameterIndex = parameterIndexBeforeEndOfWhere(originalSql, originalWhere,
                boundSql.getParameterMappings().size());
        for (Table table : tenantTables) {
            String condition = qualifier(table) + "." + TENANT_COLUMN + " = " + PARAM_PLACEHOLDER;
            String text = whereText(statement) == null
                    ? condition
                    : "(" + whereText(statement) + ") AND " + condition;
            Expression where = CCJSqlParserUtil.parseCondExpression(text);
            setWhere(statement, where);
        }
        String newSql = statement.toString().replace(PARAM_PLACEHOLDER, "?");
        BoundSql newBoundSql = copyBoundSql(ms.getConfiguration(), boundSql, newSql,
                tenantTables.size(), whereParameterIndex);
        newBoundSql.setAdditionalParameter(PARAM_NAME, tenantId);
        return copyMappedStatement(ms, newBoundSql);
    }

    /** 查询语句：主表和关联到的表都要加租户条件 */
    private void collectTables(PlainSelect select, List<Table> tables) throws JSQLParserException {
        if (select.getFromItem() instanceof Table table) {
            tables.add(table);
        } else {
            throw unsupported(select.toString());
        }
        if (select.getJoins() != null) {
            for (Join join : select.getJoins()) {
                if (join.getRightItem() instanceof Table joinedTable) {
                    tables.add(joinedTable);
                } else {
                    throw unsupported(select.toString());
                }
            }
        }
    }

    private String whereText(Statement statement) {
        if (statement instanceof Select select) {
            return text(select.getPlainSelect().getWhere());
        }
        if (statement instanceof Update update) {
            return text(update.getWhere());
        }
        if (statement instanceof Delete delete) {
            return text(delete.getWhere());
        }
        throw unsupported(statement.toString());
    }

    private void setWhere(Statement statement, Expression where) {
        if (statement instanceof Select select) {
            select.getPlainSelect().setWhere(where);
        } else if (statement instanceof Update update) {
            update.setWhere(where);
        } else if (statement instanceof Delete delete) {
            delete.setWhere(where);
        }
    }

    private String text(Expression expression) {
        return expression == null ? null : expression.toString();
    }

    /** 表在语句里的名字：有别名用别名，没有别名用表名 */
    private String qualifier(Table table) {
        if (table.getAlias() != null) {
            return table.getAlias().getName();
        }
        return table.getName();
    }

    private boolean isTableWithoutTenant(Table table) {
        return TABLES_WITHOUT_TENANT.contains(table.getName().replace("`", "").toLowerCase());
    }

    private BizException unsupported(String sql) {
        return new BizException(ErrorCode.SYSTEM_ERROR,
                "租户拦截器无法处理这种写法的语句，请改写为简单查询：" + sql);
    }

    /**
     * 复制一份 BoundSql，只替换 SQL 文本，其余内容（参数映射、动态 SQL 产生的附加参数）保持不变。
     * 租户条件插入在 WHERE 中，因此租户参数映射也必须插在 WHERE 原有参数之后，
     * 不能简单追加到参数列表末尾，否则 LIMIT 等 WHERE 之后的参数会错位。
     */
    @SuppressWarnings("unchecked")
    private BoundSql copyBoundSql(Configuration configuration, BoundSql origin, String newSql,
                                  int tenantParamCount, int insertIndex) {
        List<ParameterMapping> mappings = new ArrayList<>(origin.getParameterMappings());
        List<ParameterMapping> tenantMappings = new ArrayList<>();
        for (int i = 0; i < tenantParamCount; i++) {
            tenantMappings.add(new ParameterMapping.Builder(configuration, PARAM_NAME, Long.class).build());
        }
        mappings.addAll(Math.min(insertIndex, mappings.size()), tenantMappings);
        BoundSql copied = new BoundSql(configuration, newSql, mappings, origin.getParameterObject());
        MetaObject metaObject = SystemMetaObject.forObject(origin);
        Map<String, Object> additionalParameters =
                (Map<String, Object>) metaObject.getValue("additionalParameters");
        additionalParameters.forEach(copied::setAdditionalParameter);
        return copied;
    }

    private int placeholderCount(String text) {
        if (text == null) {
            return 0;
        }
        int count = 0;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '?') {
                count++;
            }
        }
        return count;
    }

    /**
     * 计算租户参数在参数列表中的插入位置：原 WHERE 表达式结束前的占位符数量。
     * 这样 UPDATE 的 SET 参数和 SELECT 的 LIMIT 参数都不会错位。
     */
    private int parameterIndexBeforeEndOfWhere(String sql, String where, int totalParameters) {
        if (where == null) {
            return 0;
        }
        int whereKeyword = sql.toUpperCase().lastIndexOf(" WHERE ");
        int whereStart = whereKeyword < 0 ? sql.indexOf(where) : sql.indexOf(where, whereKeyword);
        if (whereStart < 0) {
            return totalParameters;
        }
        return placeholderCount(sql.substring(0, whereStart + where.length()));
    }

    /** 复制一份 MappedStatement，只替换 SQL 的来源 */
    private MappedStatement copyMappedStatement(MappedStatement ms, BoundSql boundSql) {
        SqlSource sqlSource = parameter -> boundSql;
        MappedStatement.Builder builder = new MappedStatement.Builder(ms.getConfiguration(), ms.getId(),
                sqlSource, ms.getSqlCommandType());
        builder.resource(ms.getResource())
                .fetchSize(ms.getFetchSize())
                .statementType(ms.getStatementType())
                .keyGenerator(ms.getKeyGenerator())
                .timeout(ms.getTimeout())
                .parameterMap(ms.getParameterMap())
                .resultMaps(ms.getResultMaps())
                .resultSetType(ms.getResultSetType())
                .cache(ms.getCache())
                .flushCacheRequired(ms.isFlushCacheRequired())
                .useCache(ms.isUseCache());
        if (ms.getKeyProperties() != null) {
            builder.keyProperty(String.join(",", ms.getKeyProperties()));
        }
        if (ms.getKeyColumns() != null) {
            builder.keyColumn(String.join(",", ms.getKeyColumns()));
        }
        return builder.build();
    }

    @Override
    public Object plugin(Object target) {
        return target instanceof Executor ? Plugin.wrap(target, this) : target;
    }

    @Override
    public void setProperties(java.util.Properties properties) {
        // 没有额外配置
    }
}
