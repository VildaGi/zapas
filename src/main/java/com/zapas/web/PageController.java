package com.zapas.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Ссылка-приглашение /invite/{token} открывает то же одностраничное приложение. */
@Controller
public class PageController {

    @GetMapping("/invite/{token}")
    public String invite() {
        return "forward:/index.html";
    }
}
