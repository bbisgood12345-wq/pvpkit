package kit;

import com.google.gson.*;
import net.minecraft.client.Minecraft;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;

final class Modrinth {
    record Result(String id, String title) {}
    private static final HttpClient HTTP = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();

    private static HttpRequest get(String url) {
        return HttpRequest.newBuilder(URI.create(url)).header("User-Agent", "DonutPvPKit/1.0").build();
    }
    private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }
    private static CompletableFuture<JsonElement> json(String url) {
        return HTTP.sendAsync(get(url), HttpResponse.BodyHandlers.ofString()).thenApply(r -> JsonParser.parseString(r.body()));
    }

    static CompletableFuture<List<Result>> search(String query) {
        String facets = "[[\"project_type:resourcepack\"],[\"versions:1.21.4\"]]";
        return json("https://api.modrinth.com/v2/search?limit=40&query=" + enc(query) + "&facets=" + enc(facets)).thenApply(j -> {
            List<Result> list = new ArrayList<>();
            for (JsonElement h : j.getAsJsonObject().getAsJsonArray("hits")) {
                var o = h.getAsJsonObject();
                list.add(new Result(o.get("project_id").getAsString(), o.get("title").getAsString()));
            }
            return list;
        });
    }

    static CompletableFuture<Void> add(Result result) {
        String url = "https://api.modrinth.com/v2/project/" + result.id() + "/version?game_versions=" + enc("[\"1.21.4\"]");
        return json(url).thenCompose(j -> {
            var file = j.getAsJsonArray().get(0).getAsJsonObject().getAsJsonArray("files").get(0).getAsJsonObject();
            String name = Path.of(file.get("filename").getAsString()).getFileName().toString();
            if (!name.endsWith(".zip")) throw new IllegalStateException("Not a zip");
            Path target = Minecraft.getInstance().getResourcePackDirectory().resolve(name);
            return HTTP.sendAsync(get(file.get("url").getAsString()), HttpResponse.BodyHandlers.ofFile(target)).thenAccept(r -> {
                if (r.statusCode() != 200) throw new IllegalStateException("Download failed");
                Minecraft.getInstance().execute(() -> Pack.enable("file/" + name));
            });
        });
    }
}
