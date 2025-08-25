package Aplicacao.com.example.demo.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Map;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.stereotype.Service;

@Service
public class InfoSeleniumService {

    public Map<String, String> analisar(String url) throws Exception {
        System.out.println("Analisando URL com Selenium: " + url);
        ChromeOptions options = new ChromeOptions();
        // options.addArguments("--headless"); // pode ativar depois
        options.addArguments("--disable-gpu");
        options.addArguments("--no-sandbox");

        WebDriver driver = new ChromeDriver(options);
        Map<String, String> resposta = new HashMap<>();

        try {
            driver.get(url);

            // Espera até que a página carregue completamente via JS
            WebDriverWait wait = new WebDriverWait(driver, java.time.Duration.ofSeconds(30));
            wait.until(webDriver -> ((JavascriptExecutor) webDriver)
                    .executeScript("return document.readyState").equals("complete"));

            // === Título ===
            try {
                WebElement h1 = driver.findElement(By.tagName("h1"));
                resposta.put("titulo", h1.getText());
                resposta.put("tipoTitulo", tipoDeTexto(h1.getText()));
            } catch (Exception e) {
                // Se não encontrar <h1>, tenta pegar título pelo <title>
                String title = driver.getTitle();
                resposta.put("titulo", title != null ? title : "Não encontrado");
                resposta.put("tipoTitulo", title != null ? tipoDeTexto(title) : "Sem título");
            }

            // === Autor/Fonte ===
            // Captura do autor
            String autor = "";
            try {
                WebElement metaAuthor = driver.findElement(By.cssSelector(
                        "meta[name=author], "
                        + "meta[property=article:author], "
                        + "meta[name=byline], "
                        + "meta[name=dc.creator], "
                        + "meta[name=creator], "
                        + "meta[name=publisher], "
                        + "meta[property=book:author], "
                        + "meta[name=twitter:creator], "
                        + "meta[property=og:author]"
                ));
                autor = metaAuthor.getAttribute("content");
                if (autor == null || autor.isEmpty()) {
                    // fallback: procurar elementos visíveis na página
                    try {
                        WebElement authorEl = driver.findElement(By.cssSelector(
                                "[class*='author'], "
                                + "[class*='byline'], "
                                + "[class*='credit'], "
                                + "[class*='creator'], "
                                + "[class*='contributor'], "
                                + "[id*='author'], "
                                + "[id*='byline'], "
                                + "span[itemprop='author'], "
                                + "a[rel='author']"
                        ));
                        autor = authorEl.getText();
                    } catch (Exception ignored) {
                    }
                }
            } catch (Exception ignored) {
            }
            resposta.put("autor", autor != null ? autor : "");

// Captura da fonte (domínio)
    try {
        java.net.URL urlObj = new java.net.URL(url);
                String dominio = urlObj.getHost();
                resposta.put("fonte", dominio);
            } catch (Exception ignored) {
                resposta.put("fonte", "");
            }
            // === Data ===
            String data = "";
            try {
                // 1. Primeiro tenta pegar via meta tags
                try {
                    WebElement metaDate = driver.findElement(By.cssSelector(
                            "meta[name='date'], "
                            + "meta[name='dc.date'], "
                            + "meta[name='dc.date.issued'], "
                            + "meta[name='dc:date'], "
                            + "meta[property='article:published'], "
                            + "meta[property='article:published_time'], "
                            + "meta[property='og:published_time'], "
                            + "meta[itemprop='datePublished'], "
                            + "time[datetime]"
                    ));
                    data = metaDate.getAttribute("content");
                    if (data == null || data.isEmpty()) {
                        data = metaDate.getAttribute("datetime");
                    }
                } catch (Exception ignored) {
                }

                // 2. Se não encontrou, busca qualquer span ou elemento com data-content ou datetime
                if (data == null || data.isEmpty()) {
                    for (WebElement el : driver.findElements(By.cssSelector("span[data-content], *[data-content], time[datetime]"))) {
                        String valor = el.getAttribute("data-content");
                        if (valor == null || valor.isEmpty()) {
                            valor = el.getAttribute("datetime");
                        }
                        if (valor != null && valor.matches(".*\\d{4}.*")) { // contém ano
                            data = valor;
                            break;
                        }
                    }
                }

                // 3. Se ainda não encontrou, tenta pegar texto visível que pareça data
                if (data == null || data.isEmpty()) {
                    try {
                        WebElement dateEl = driver.findElement(By.cssSelector(
                                "[class*='date'], [class*='timestamp'], [class*='published'], [class*='time']"
                        ));
                        data = dateEl.getText();
                    } catch (Exception ignored) {
                    }
                }

                // 4. Por último, regex no corpo da página
                if (data == null || data.isEmpty()) {
                    String bodyText = driver.findElement(By.tagName("body")).getText();
                    java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4}").matcher(bodyText);
                    if (matcher.find()) {
                        data = matcher.group();
                    }
                }

                resposta.put("data", tentarFormatarData(data));
            } catch (Exception e) {
                resposta.put("data", "");
            }


        
    }

    private String tentarFormatarData(String data) {
        if (data == null || data.isEmpty()) {
            return "";
        }

        String[] formatos = {"yyyy-MM-dd'T'HH:mm:ss.SSSX", "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssX", "yyyy-MM-dd'T'HH:mm:ssXXX", "yyyy-MM-dd'T'HH:mm:ss", "yyyy-MM-dd",
            "dd/MM/yyyy", "dd-MM-yyyy"};

        for (String formato : formatos) {
            try {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern(formato);
                if (formato.contains("X")) {
                    return OffsetDateTime.parse(data, formatter).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
                } else if (formato.contains("HH")) {
                    LocalDateTime dateTime = LocalDateTime.parse(data, formatter);
                    return dateTime.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
                } else {
                    LocalDate date = LocalDate.parse(data, formatter);
                    return date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
                }
            } catch (DateTimeParseException ignored) {
            }
        }
        return data;
    }

    private String tipoDeTexto(String texto) {
        if (texto.equals(texto.toUpperCase())) {
            return "O título está todo em MAIÚSCULAS.";
        }
        if (texto.equals(texto.toLowerCase())) {
            return "O título está todo em minúsculas.";
        }
        return "O título está misturado.";
    }
}
