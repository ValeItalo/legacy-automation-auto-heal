package com.autoheal.legado.controller;

import com.autoheal.legado.config.AuthInterceptor;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class LoginController {

    private final String expectedUsername;
    private final String expectedPassword;

    public LoginController(
            @Value("${legado.auth.username:admin}") String expectedUsername,
            @Value("${legado.auth.password:admin123}") String expectedPassword) {
        this.expectedUsername = expectedUsername;
        this.expectedPassword = expectedPassword;
    }

    @GetMapping("/login")
    public String loginForm(HttpSession session) {
        if (session.getAttribute(AuthInterceptor.SESSION_USER_KEY) != null) {
            return "redirect:/equipamentos";
        }
        return "login";
    }

    @PostMapping("/login")
    public String login(
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String password,
            HttpSession session,
            Model model) {
        if (expectedUsername.equals(username) && expectedPassword.equals(password)) {
            session.setAttribute(AuthInterceptor.SESSION_USER_KEY, username);
            return "redirect:/equipamentos";
        }
        model.addAttribute("erro", "Usuário ou senha inválidos.");
        return "login";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login";
    }
}
