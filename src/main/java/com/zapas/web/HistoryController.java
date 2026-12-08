package com.zapas.web;

import com.zapas.service.HistoryService;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class HistoryController {

    private final HistoryService history;

    public HistoryController(HistoryService history) {
        this.history = history;
    }

    /** История покупок дома. q — часть названия, itemId — только покупки этого товара. */
    @GetMapping("/purchases")
    public Dto.PurchasePage purchases(@RequestParam(required = false) String q,
                                      @RequestParam(required = false) UUID itemId,
                                      @RequestParam(defaultValue = "30") int limit,
                                      @RequestParam(defaultValue = "0") int offset) {
        return history.search(q, itemId, limit, offset);
    }
}
