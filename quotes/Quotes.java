import java.io.IOException;

public class Quotes {
    record Quote(String material, int grams, int rubPerGram, int setupRub, int totalRub) {}

    public static void main(String[] args) throws IOException {
        String catalog = System.getenv("MATERIALS_URL");
        int setup = Integer.parseInt(System.getenv("SETUP_RUB"));
        Api.start(request -> {
            String[] path = request.getRequestURI().getPath().split("/", -1);
            if (!request.getRequestMethod().equals("GET") || path.length != 4 || !path[1].equals("quotes"))
                throw new Api.Problem(404, "Расчёт не найден");
            String code = Api.material(path[2]);
            int grams = Api.grams(path[3]);
            int price = Api.get(catalog + "/materials/" + code).get("rubPerGram").getAsInt();
            return new Api.Reply(200, new Quote(code, grams, price, setup, setup + grams * price));
        });
    }
}
