package com.example.voucher.module.push.infrastructure;

import com.example.voucher.common.context.TenantContext;
import com.example.voucher.common.enums.TargetSystem;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.module.push.domain.PushVoucherSource;
import com.example.voucher.module.push.domain.PushVoucherSourcePort;
import com.example.voucher.module.push.domain.VoucherPushRequest;
import com.example.voucher.module.tenant.infrastructure.entity.AcctBookRow;
import com.example.voucher.module.tenant.infrastructure.mapper.BookMapper;
import com.example.voucher.module.voucher.infrastructure.entity.VoucherEntryRow;
import com.example.voucher.module.voucher.infrastructure.entity.VoucherPushRow;
import com.example.voucher.module.voucher.infrastructure.mapper.VoucherMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/** 从凭证表组装推送请求。 */
@Component
public class VoucherPushSourceAdapter implements PushVoucherSourcePort {

    private static final TypeReference<List<VoucherPushRequest.Assist>> ASSIST_LIST =
            new TypeReference<>() {
            };

    private final VoucherMapper voucherMapper;
    private final BookMapper bookMapper;
    private final ObjectMapper objectMapper;

    public VoucherPushSourceAdapter(VoucherMapper voucherMapper, BookMapper bookMapper,
                                    ObjectMapper objectMapper) {
        this.voucherMapper = voucherMapper;
        this.bookMapper = bookMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    public Optional<PushVoucherSource> load(long tenantId, long voucherId, String requestNo) {
        return TenantContext.runWithoutTenantAndContext(() -> loadWithoutTenant(
                tenantId, voucherId, requestNo));
    }

    private Optional<PushVoucherSource> loadWithoutTenant(long tenantId, long voucherId,
                                                          String requestNo) {
        VoucherPushRow voucher = voucherMapper.findVoucherForPush(tenantId, voucherId);
        if (voucher == null) {
            return Optional.empty();
        }
        AcctBookRow book = bookMapper.findById(voucher.getAcctBookId());
        if (book == null || book.getTargetSystem() == null) {
            throw new BizException(ErrorCode.BOOK_NOT_FOUND,
                    "凭证所属账套不存在或未配置下游平台：" + voucher.getAcctBookId());
        }
        List<VoucherPushRequest.Entry> entries = voucherMapper
                .findEntriesForPush(tenantId, voucherId).stream()
                .map(this::toEntry)
                .toList();
        VoucherPushRequest request = new VoucherPushRequest(book.getBookCode(), requestNo,
                voucher.getVoucherNo(), voucher.getVoucherWord(), voucher.getPostingDate(),
                voucher.getSummary(), voucher.getTotalDebit(), voucher.getTotalCredit(), entries);
        return Optional.of(new PushVoucherSource(TargetSystem.valueOf(book.getTargetSystem()),
                book.getBookCode(), request));
    }

    private VoucherPushRequest.Entry toEntry(VoucherEntryRow row) {
        return new VoucherPushRequest.Entry(row.getLineNo(), row.getSummary(),
                row.getAccountCode(), row.getAccountName(), row.getSide(), row.getAmount(),
                readAssists(row.getAssistJson()));
    }

    private List<VoucherPushRequest.Assist> readAssists(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, ASSIST_LIST);
        } catch (JsonProcessingException e) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "凭证辅助核算解析失败");
        }
    }
}
