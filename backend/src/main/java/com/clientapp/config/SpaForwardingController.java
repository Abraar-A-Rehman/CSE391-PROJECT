package com.clientapp.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * When the React build is served by Spring Boot, browser routes such as /clients/42 must
 * return index.html so React Router can handle them. The routes are listed explicitly so
 * that static files (/assets/*.js) and /api/** are never affected.
 */
@Controller
public class SpaForwardingController {

    @GetMapping({"/", "/login", "/register", "/accept-invite", "/account", "/team", "/audit", "/clients", "/clients/**"})
    public String forward() {
        return "forward:/index.html";
    }
}
