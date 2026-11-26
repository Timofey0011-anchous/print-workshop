import java.io.IOException;
import java.util.List;

public class Materials {
    record Material(String code, String name, int rubPerGram) {}
    static final List<Material> CATALOG = List.of(
            new Material("pla", "PLA", 3),
            new Material("petg", "PETG", 4),
            new Material("tpu", "Гибкий TPU", 7));

    public static void main(String[] args) throws IOException {
        Api.start(request -> {
            String path = request.getRequestURI().getPath();
            if (request.getRequestMethod().equals("GET")) {
                if (path.equals("/materials")) return new Api.Reply(200, CATALOG);
                for (var material : CATALOG) {
                    if (path.equals("/materials/" + material.code())) return new Api.Reply(200, material);
                }
            }
            throw new Api.Problem(404, "Материал или маршрут не найден");
        });
    }
}
