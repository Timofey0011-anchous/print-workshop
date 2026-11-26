import com.google.gson.JsonElement;
import com.sun.net.httpserver.HttpExchange;

public class Orders {
    public static void main(String[] args) throws Exception {
        var store = new OrderStore();
        store.init();
        String quotes = System.getenv("QUOTES_URL");
        Api.start(request -> {
            String path = request.getRequestURI().getPath();
            if (request.getRequestMethod().equals("POST") && path.equals("/orders"))
                return create(request, store, quotes);
            if (request.getRequestMethod().equals("GET") && path.matches("/orders/[1-9][0-9]{0,17}")) {
                long id = Long.parseLong(path.substring("/orders/".length()));
                return new Api.Reply(200, store.find(id).orElseThrow(() -> new Api.Problem(404, "Заявка не найдена")));
            }
            throw new Api.Problem(404, "Маршрут не найден");
        });
    }

    private static Api.Reply create(HttpExchange request, OrderStore store, String quotes) throws Exception {
        var body = Api.readJson(request);
        String model = Api.text(body, "model");
        if (model.isBlank() || model.length() > 100 || model.indexOf(0) >= 0)
            throw new Api.Problem(400, "Название модели должно содержать от 1 до 100 символов");
        String code = Api.material(Api.text(body, "material"));
        JsonElement weight = body.get("grams");
        if (weight == null || !weight.isJsonPrimitive() || !weight.getAsJsonPrimitive().isNumber())
            throw new Api.Problem(400, "Укажи вес модели в граммах");
        int grams = Api.grams(weight.getAsString());
        int total = Api.get(quotes + "/quotes/" + code + "/" + grams).get("totalRub").getAsInt();
        return new Api.Reply(201, store.save(model, code, grams, total));
    }
}
