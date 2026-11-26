import com.google.gson.*;
import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.Executors;

final class Api {
    private static final Gson JSON = new Gson();
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(2)).build();

    record Reply(int status, Object body) {}
    interface Route {
        Reply handle(HttpExchange request) throws Exception;
    }

    static class Problem extends RuntimeException {
        final int status;
        Problem(int status, String message) {
            super(message);
            this.status = status;
        }
    }

    static void start(Route route) throws IOException {
        int port = Integer.parseInt(System.getenv("PORT"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", request -> {
            try (request) {
                Reply reply;
                String path = request.getRequestURI().getPath();
                try {
                    reply = path.equals("/health") && request.getRequestMethod().equals("GET")
                            ? new Reply(200, Map.of("status", "ok")) : route.handle(request);
                } catch (Problem e) {
                    reply = new Reply(e.status, Map.of("error", e.getMessage()));
                } catch (Exception e) {
                    e.printStackTrace(System.err);
                    reply = new Reply(500, Map.of("error", "Ошибка сервиса"));
                }
                byte[] bytes = JSON.toJson(reply.body()).getBytes(StandardCharsets.UTF_8);
                request.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
                request.sendResponseHeaders(reply.status(), bytes.length);
                request.getResponseBody().write(bytes);
                System.out.printf("%s %s -> %d%n", request.getRequestMethod(), path, reply.status());
            }
        });
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.start();
        System.out.println("HTTP port " + port);
    }

    static JsonObject readJson(HttpExchange request) throws IOException {
        byte[] body = request.getRequestBody().readNBytes(4097);
        if (body.length > 4096) throw new Problem(413, "Слишком большая заявка");
        try {
            JsonElement value = JsonParser.parseString(new String(body, StandardCharsets.UTF_8));
            if (value.isJsonObject()) return value.getAsJsonObject();
        } catch (JsonParseException ignored) {
            // Некорректный JSON получает тот же ответ, что и пустое тело.
        }
        throw new Problem(400, "Ожидался объект JSON");
    }

    static String text(JsonObject body, String key) {
        JsonElement value = body.get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString())
            throw new Problem(400, "Нужно текстовое поле " + key);
        return value.getAsString().strip();
    }

    static int grams(String value) {
        if (!value.matches("[1-9][0-9]{0,3}") || Integer.parseInt(value) > 2000)
            throw new Problem(400, "Вес должен быть целым числом от 1 до 2000 г");
        return Integer.parseInt(value);
    }

    static String material(String value) {
        if (!value.matches("[a-z]{2,12}")) throw new Problem(400, "Некорректный код пластика");
        return value;
    }

    static JsonObject get(String url) throws InterruptedException {
        var request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(5)).GET().build();
        try {
            var response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            System.out.printf("GET %s -> %d%n", url, response.statusCode());
            if (response.statusCode() == 404) throw new Problem(404, "Такого пластика нет");
            if (response.statusCode() != 200) throw new Problem(502, "Ошибка внутреннего сервиса");
            return JsonParser.parseString(response.body()).getAsJsonObject();
        } catch (IOException e) {
            System.err.println("Ошибка обращения к " + url + " " + e.getMessage());
            throw new Problem(503, "Внутренний сервис недоступен");
        }
    }
}
