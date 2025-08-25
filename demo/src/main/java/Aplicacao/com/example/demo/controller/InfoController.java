package Aplicacao.com.example.demo.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import Aplicacao.com.example.demo.service.InfoJsoupService;
import Aplicacao.com.example.demo.service.InfoSeleniumService;

@RestController
@RequestMapping("/info")
public class InfoController {

    private final InfoJsoupService jsoupService;
    private final InfoSeleniumService seleniumService;

    public InfoController(InfoJsoupService jsoupService, InfoSeleniumService seleniumService) {
        this.jsoupService = jsoupService;
        this.seleniumService = seleniumService;
    }

    @GetMapping("/analisar")
    public ResponseEntity<?> analisarUrl(@RequestParam String url) {
        try {
            // Primeiro tenta com Jsoup
            Map<String, String> resultado = jsoupService.analisarJsoup(url);

            // Se Jsoup não achou nada, tenta Selenium
            if (resultado == null
                    || resultado.isEmpty()
                    || resultado.getOrDefault("titulo", "").isEmpty()) {
                System.out.println("Chamando Selenium para: " + url);
                resultado = seleniumService.analisar(url);
            }

            return ResponseEntity.ok(resultado);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Erro ao processar a URL: " + e.getMessage());
        }
    }
}
