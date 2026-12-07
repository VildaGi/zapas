package com.zapas.repo;

import com.zapas.domain.ListDetails;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class PurchaseRepository {

    /** Строка истории покупок. */
    public record Row(UUID id, String name, BigDecimal quantity, String unit, BigDecimal price,
                      String currency, String store, Instant at, String buyer, String source) {}

    /** Последние известные цены: по товару (product_id) и по названию, если товар не привязан. */
    public record LastPrices(Map<UUID, BigDecimal> byProduct, Map<String, BigDecimal> byName) {
        public BigDecimal find(UUID productId, String name) {
            if (productId != null && byProduct.containsKey(productId)) return byProduct.get(productId);
            return name == null ? null : byName.get(name.trim().toLowerCase(Locale.ROOT));
        }
    }

    private static final int RECENT_PER_PRODUCT = 5;
    private static final int PRICE_LOOKBACK = 2000;

    private final JdbcClient jdbc;

    public PurchaseRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(UUID h, UUID productId, UUID listItemId, String productName, String currency,
                       UUID userId, Instant at, String source, ListDetails d) {
        jdbc.sql("""
                insert into purchases(household_id, product_id, list_item_id, product_name, quantity, unit,
                                      total_price, store_name, currency, purchased_by, purchased_at, source)
                values (:h, :p, :li, :n, :q, :un, :price, :store, :c, :u, :at, :src)
                """)
                .param("h", h).param("p", productId).param("li", listItemId).param("n", productName)
                .param("q", d.quantity() != null ? d.quantity() : BigDecimal.ONE).param("un", d.unit())
                .param("price", d.price()).param("store", d.store())
                .param("c", currency).param("u", userId).param("at", Db.ts(at)).param("src", source)
                .update();
    }

    /** Покупка без данных о количестве, цене и магазине (кнопка «Купил» без позиции в списке). */
    public void insert(UUID h, UUID productId, UUID listItemId, String productName, String currency,
                       UUID userId, Instant at, String source) {
        insert(h, productId, listItemId, productName, currency, userId, at, source, ListDetails.EMPTY);
    }

    /** Позицию списка поправили после покупки: обновляем и запись в истории. */
    public void updateByListItem(UUID listItemId, ListDetails d) {
        jdbc.sql("""
                update purchases
                   set quantity = :q, unit = :un, total_price = :price, store_name = :store
                 where list_item_id = :id
                """)
                .param("q", d.quantity() != null ? d.quantity() : BigDecimal.ONE).param("un", d.unit())
                .param("price", d.price()).param("store", d.store()).param("id", listItemId)
                .update();
    }

    public void deleteByListItem(UUID listItemId) {
        jdbc.sql("delete from purchases where list_item_id = :id").param("id", listItemId).update();
    }

    /** Даты последних покупок каждого товара дома, от новой к старой (для «куплено N дней назад» и подсказки срока). */
    public Map<UUID, List<Instant>> recentByProduct(UUID h) {
        Map<UUID, List<Instant>> m = new HashMap<>();
        jdbc.sql("""
                select product_id, purchased_at from (
                    select product_id, purchased_at,
                           row_number() over (partition by product_id order by purchased_at desc) as rn
                      from purchases
                     where household_id = :h and product_id is not null
                ) t
                 where rn <= :lim
                 order by product_id, purchased_at desc
                """)
                .param("h", h).param("lim", RECENT_PER_PRODUCT)
                .query((rs, i) -> {
                    m.computeIfAbsent(rs.getObject("product_id", UUID.class), k -> new ArrayList<>())
                            .add(Db.instant(rs.getObject("purchased_at", OffsetDateTime.class)));
                    return 0;
                }).list();
        return m;
    }

    public LastPrices lastPrices(UUID h) {
        Map<UUID, BigDecimal> byProduct = new HashMap<>();
        Map<String, BigDecimal> byName = new HashMap<>();
        jdbc.sql("""
                select product_id, product_name, total_price from purchases
                 where household_id = :h and total_price is not null
                 order by purchased_at desc
                 limit :lim
                """)
                .param("h", h).param("lim", PRICE_LOOKBACK)
                .query((rs, i) -> {
                    UUID pid = rs.getObject("product_id", UUID.class);
                    BigDecimal price = rs.getBigDecimal("total_price");
                    if (pid != null) byProduct.putIfAbsent(pid, price);
                    byName.putIfAbsent(rs.getString("product_name").trim().toLowerCase(Locale.ROOT), price);
                    return 0;
                }).list();
        return new LastPrices(byProduct, byName);
    }

    /** История покупок дома: по названию (подстрока без учёта регистра) и/или по товару. Берёт limit строк. */
    public List<Row> search(UUID h, String q, UUID productId, int limit, int offset) {
        StringBuilder sql = new StringBuilder("""
                select p.id, p.product_name, p.quantity, p.unit, p.total_price, p.currency, p.store_name,
                       p.purchased_at, p.source, u.email as buyer
                  from purchases p
                  join app_users u on u.id = p.purchased_by
                 where p.household_id = :h
                """);
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("h", h);
        if (q != null && !q.isBlank()) {
            sql.append(" and p.product_name ilike :q escape '\\'");
            params.put("q", "%" + escapeLike(q.trim()) + "%");
        }
        if (productId != null) {
            sql.append(" and p.product_id = :pid");
            params.put("pid", productId);
        }
        sql.append(" order by p.purchased_at desc, p.id limit :lim offset :off");
        params.put("lim", limit);
        params.put("off", offset);

        return jdbc.sql(sql.toString()).params(params)
                .query((rs, i) -> new Row(
                        rs.getObject("id", UUID.class),
                        rs.getString("product_name"),
                        rs.getBigDecimal("quantity"),
                        rs.getString("unit"),
                        rs.getBigDecimal("total_price"),
                        rs.getString("currency"),
                        rs.getString("store_name"),
                        Db.instant(rs.getObject("purchased_at", OffsetDateTime.class)),
                        rs.getString("buyer"),
                        rs.getString("source")))
                .list();
    }

    static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
