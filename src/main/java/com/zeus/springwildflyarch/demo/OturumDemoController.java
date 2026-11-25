package com.zeus.springwildflyarch.demo;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * {@code sessionId} log alanını denemek için örnek uç. Bu uygulamada login yoktur; HTTP oturumunu
 * yalnız bu uç açar/kapatır. Gerçek uygulamada oturumu login akışı açar — log tarafı aynıdır:
 * oturum varsa framework ({@code RequestLoggingFilter}) alanı kendisi doldurur, burada log'la
 * ilgili hiçbir kod yoktur.
 */
@RestController
@RequestMapping("/api/demo/oturum")
public class OturumDemoController {

    @PostMapping
    public String ac(HttpServletRequest request) {
        request.getSession(true);
        return "oturum açıldı";
    }

    @DeleteMapping
    public ResponseEntity<Void> kapat(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return ResponseEntity.noContent().build();
    }
}
