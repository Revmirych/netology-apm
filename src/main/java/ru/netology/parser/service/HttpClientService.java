package ru.netology.parser.service;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;

@Service
public class HttpClientService {

    private static final Logger log = LoggerFactory.getLogger(HttpClientService.class);
    private final WebClient webClient;

    public HttpClientService() {
        this.webClient = WebClient.builder()
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(10 * 1024 * 1024))
                .build();
    }

    /**
     * Получение HTML контента через WebFlux WebClient
     * Используется для межсервисного взаимодействия
     */
    public Mono<String> fetchContent(String url) {
        return webClient.get()
                .uri(url)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(10))
                .doOnError(error -> log.error("Error fetching URL: {}", url, error))
                .onErrorReturn("");
    }

    /**
     * Получение Document через WebClient (реактивный подход)
     */
    public Mono<Document> fetchDocument(String url) {
        return fetchContent(url)
                .map(content -> {
                    if (content.isEmpty()) {
                        return null;
                    }
                    return Jsoup.parse(content, url);
                });
    }
}
