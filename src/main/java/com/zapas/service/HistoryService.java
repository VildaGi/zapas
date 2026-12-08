package com.zapas.service;

import com.zapas.context.CurrentContext;
import com.zapas.domain.NotFoundException;
import com.zapas.domain.StockItem;
import com.zapas.repo.PurchaseRepository;
import com.zapas.repo.StockRepository;
import com.zapas.web.Dto;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HistoryService {

    private static final int MAX_LIMIT = 100;

    private final CurrentContext ctx;
    private final PurchaseRepository purchases;
    private final StockRepository stock;

    public HistoryService(CurrentContext ctx, PurchaseRepository purchases, StockRepository stock) {
        this.ctx = ctx;
        this.purchases = purchases;
        this.stock = stock;
    }

    /** История покупок дома; q — подстрока названия, itemId — только покупки этого товара. */
    @Transactional(readOnly = true)
    public Dto.PurchasePage search(String q, UUID itemId, int limit, int offset) {
        UUID h = ctx.householdId();
        int lim = Math.max(1, Math.min(MAX_LIMIT, limit));
        int off = Math.max(0, offset);

        UUID productId = null;
        if (itemId != null) {
            StockItem it = stock.find(h, itemId).orElseThrow(() -> new NotFoundException("Товар не найден"));
            productId = it.productId();
        }
        List<PurchaseRepository.Row> rows = purchases.search(h, q, productId, lim + 1, off);   // +1 = есть ли ещё
        boolean more = rows.size() > lim;
        List<Dto.Purchase> items = rows.stream().limit(lim)
                .map(r -> new Dto.Purchase(r.id(), r.name(), plain(r.quantity()), r.unit(), plain(r.price()),
                        r.currency(), r.store(), r.at().toEpochMilli(), r.buyer(), r.source()))
                .toList();
        return new Dto.PurchasePage(items, more);
    }

    private static java.math.BigDecimal plain(java.math.BigDecimal v) {
        return v == null ? null : new java.math.BigDecimal(v.stripTrailingZeros().toPlainString());
    }
}
