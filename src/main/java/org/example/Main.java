package org.example;
import java.util.concurrent.TimeUnit;
import java.io.IOException;
import java.util.logging.Logger;
import java.util.logging.Level;

public class Main {
    private static final Logger logger = Logger.getLogger(Main.class.getName());
    public static void main(String[] args) {
        CrptApi api = new CrptApi(TimeUnit.SECONDS, 2); // 2 запроса в секунду

        Runnable task = () -> {
            CrptApi.Document doc = new CrptApi.Document();
            doc.doc_id = "123";
            doc.doc_status = "NEW";
            doc.doc_type = "TYPE_A";
            doc.owner_inn = "1234567890";
            String signature = "some_signature";
            try {
                api.createDocument(doc, signature);
            } catch (IOException | InterruptedException e) {
                logger.log(Level.SEVERE, "Ошибка при создании документа", e);
            }
        };

        for (int i = 0; i < 5; i++) {
            new Thread(task, "Thread-" + i).start();
        }
    }
}