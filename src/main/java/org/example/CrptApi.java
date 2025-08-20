package org.example;
import java.util.concurrent.TimeUnit;
import java.net.http.HttpClient;
import java.util.ArrayDeque;
import java.util.Deque;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;
import java.util.logging.Level;

public class CrptApi {

    private final RateLimiter rateLimiter;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private static final Logger logger = Logger.getLogger(CrptApi.class.getName());

    public CrptApi(TimeUnit timeUnit, int requestLimit) {
        this.rateLimiter = new RateLimiter(timeUnit, requestLimit);
        this.httpClient = HttpClient.newHttpClient();
        this.objectMapper = new ObjectMapper();
    }

    // Метод для создания документа
    public void createDocument(Document document, String signature) throws IOException, InterruptedException {
        rateLimiter.acquire();
        try {
            // Собираем тело запроса
            Map<String, Object> body = new HashMap<>();
            body.put("document", document);
            body.put("signature", signature);

            String json = objectMapper.writeValueAsString(body);

            // Формируем HTTP POST запрос
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://httpbin.org/post"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200 && response.statusCode() != 201) {
                throw new IOException("API error: " + response.statusCode() + " " + response.body());
            } else {
                logger.info("Документ успешно отправлен! Ответ: " + response.body());
            }
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Ошибка IO при запросе к API", e);
            throw e;
        } catch (InterruptedException e) {
            logger.log(Level.SEVERE, "Поток был прерван при запросе к API", e);
            throw e;
        }
    }

    // Внутренний класс-ограничитель запросов
    private static class RateLimiter {
        private final int requestLimit;
        private final long intervalMillis;
        private final Deque<Long> timestamps = new ArrayDeque<>();

        public RateLimiter(TimeUnit timeUnit, int requestLimit) {
            this.requestLimit = requestLimit;
            this.intervalMillis = timeUnit.toMillis(1);
        }

        public synchronized void acquire() throws InterruptedException {
            long now;
            while (true) {
                now = System.currentTimeMillis();
                // Удаляем старые таймстемпы
                while (!timestamps.isEmpty() && now - timestamps.peekFirst() >= intervalMillis) {
                    timestamps.pollFirst();
                }
                if (timestamps.size() < requestLimit) {
                    timestamps.addLast(now);
                    return;
                } else if (!timestamps.isEmpty()) {
                    long earliest = timestamps.peekFirst();
                    long waitTime = intervalMillis - (now - earliest);
                    if (waitTime > 0) {
                        wait(waitTime);
                    } else {
                        timestamps.pollFirst();
                    }
                }
            }
        }
    }

    // Внутренний класс Document
    public static class Document {
        public String doc_id;
        public String doc_status;
        public String doc_type;
        public String owner_inn;

        @Override
        public String toString() {
            return String.format("Document{id='%s', status='%s', type='%s', inn='%s'}",
                    doc_id, doc_status, doc_type, owner_inn);
        }
    }
}
