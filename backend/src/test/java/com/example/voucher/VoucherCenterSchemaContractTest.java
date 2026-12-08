package com.example.voucher;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class VoucherCenterSchemaContractTest {

    private static final String SCHEMA = readSchema();

    @Test
    void declaresAllBusinessTables() {
        String[] tables = {
                "acct_account", "acct_account_route", "acct_book", "biz_event",
                "push_task", "sys_role", "sys_role_permission", "sys_user",
                "sys_user_role", "tenant", "vch", "vch_entry", "vch_template",
                "vch_template_rule"
        };

        for (String table : tables) {
            assertThat(SCHEMA).as(table + " table declared").contains("CREATE TABLE " + table + " (");
        }
    }

    private static String readSchema() {
        try {
            return Files.readString(Path.of("src", "main", "resources", "db",
                    "migration", "V1__init.sql"));
        } catch (IOException e) {
            throw new IllegalStateException("无法读取 V1__init.sql", e);
        }
    }
}
