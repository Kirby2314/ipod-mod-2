package com.ipodmod;

import com.google.gson.*;
import com.sun.net.httpserver.HttpServer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Util;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.util.Base64;

/** Control remoto de Spotify (OAuth PKCE, sin client secret). */
public class Spotify {
    private static final String REDIRECT = "http://127.0.0.1:8888/callback";
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("ipod-spotify.json");
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static JsonObject cfg = load();
    private static String access;
    private static long expires;
    private static HttpServer server;

    public static volatile String status = "";
    public static volatile String track = "Sin reproducción";
    public static volatile String artist = "";
    public static volatile boolean playing;
    public static volatile int volume = 50;

    private static JsonObject load() {
        try { return JsonParser.parseString(Files.readString(FILE)).getAsJsonObject(); }
        catch (Exception e) { return new JsonObject(); }
    }

    private static void save() {
        try { Files.writeString(FILE, cfg.toString()); }
        catch (Exception e) { status = "No se pudo guardar la sesión"; }
    }

    public static boolean loggedIn() { return cfg.has("refresh"); }
    public static String clientId() { return cfg.has("clientId") ? cfg.get("clientId").getAsString() : ""; }

    private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }
    private static String b64(byte[] b) { return Base64.getUrlEncoder().withoutPadding().encodeToString(b); }
    private static String random() {
        byte[] b = new byte[48];
        new SecureRandom().nextBytes(b);
        return b64(b);
    }

    public static void login(String clientId) {
        if (clientId.isBlank()) { status = "Pega tu Client ID"; return; }
        try {
            cfg.addProperty("clientId", clientId.trim());
            save();
            String verifier = random(), state = random();
            String challenge = b64(MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII)));
            if (server != null) server.stop(0);
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 8888), 0);
            server.createContext("/callback", ex -> {
                String q = ex.getRequestURI().getQuery(), code = null;
                boolean ok = false;
                if (q != null) for (String p : q.split("&")) {
                    if (p.startsWith("code=")) code = p.substring(5);
                    if (p.equals("state=" + state)) ok = true;
                }
                byte[] msg = "Listo, vuelve a Minecraft.".getBytes(StandardCharsets.UTF_8);
                if (!ok || code == null) msg = "No se pudo iniciar sesion.".getBytes();
                ex.sendResponseHeaders(200, msg.length);
                ex.getResponseBody().write(msg);
                ex.close();
                if (ok && code != null) {
                    try {
                        token("grant_type=authorization_code&code=" + enc(code) + "&redirect_uri=" + enc(REDIRECT) + "&code_verifier=" + verifier);
                        status = "Conectado";
                        refresh();
                    } catch (Exception e) { status = e.getMessage(); }
                }
                new Thread(() -> server.stop(1)).start();
            });
            server.start();
            Util.getPlatform().openUri(URI.create("https://accounts.spotify.com/authorize?response_type=code&client_id=" + enc(clientId.trim())
                + "&redirect_uri=" + enc(REDIRECT) + "&scope=" + enc("user-read-playback-state user-modify-playback-state")
                + "&code_challenge_method=S256&code_challenge=" + challenge + "&state=" + state));
            status = "Autoriza en el navegador";
        } catch (Exception e) { status = "Error: " + e.getMessage(); }
    }

    private static synchronized void token(String form) throws Exception {
        HttpResponse<String> r = HTTP.send(HttpRequest.newBuilder(URI.create("https://accounts.spotify.com/api/token"))
            .header("Content-Type", "application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(form + "&client_id=" + enc(clientId()))).build(),
            HttpResponse.BodyHandlers.ofString());
        if (r.statusCode() != 200) {
            if (r.body().contains("invalid_grant")) { cfg.remove("refresh"); save(); }
            throw new Exception("Vuelve a iniciar sesión (" + r.statusCode() + ")");
        }
        JsonObject j = JsonParser.parseString(r.body()).getAsJsonObject();
        access = j.get("access_token").getAsString();
        expires = System.currentTimeMillis() + (j.get("expires_in").getAsInt() - 60) * 1000L;
        if (j.has("refresh_token")) { cfg.addProperty("refresh", j.get("refresh_token").getAsString()); save(); }
    }

    private static JsonObject api(String method, String path, String body) throws Exception {
        if (access == null || System.currentTimeMillis() > expires)
            token("grant_type=refresh_token&refresh_token=" + enc(cfg.get("refresh").getAsString()));
        HttpResponse<String> r = HTTP.send(HttpRequest.newBuilder(URI.create("https://api.spotify.com/v1/" + path))
            .header("Authorization", "Bearer " + access).header("Content-Type", "application/json")
            .method(method, method.equals("GET") ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body)).build(),
            HttpResponse.BodyHandlers.ofString());
        int c = r.statusCode();
        if (c == 404) throw new Exception("Abre Spotify y reproduce algo");
        if (c == 403) throw new Exception("Spotify lo rechazó (¿Premium?)");
        if (c >= 300) throw new Exception("Error de Spotify " + c);
        return method.equals("GET") && c == 200 ? JsonParser.parseString(r.body()).getAsJsonObject() : null;
    }

    private interface Task { void run() throws Exception; }
    private static void async(Task t) {
        Thread th = new Thread(() -> {
            try { t.run(); }
            catch (Exception e) { status = e.getMessage(); }
        });
        th.setDaemon(true);
        th.start();
    }

    private static void show(JsonObject item) {
        track = item.get("name").getAsString();
        artist = item.has("artists") ? item.getAsJsonArray("artists").get(0).getAsJsonObject().get("name").getAsString() : "";
    }

    private static void update() throws Exception {
        JsonObject j = api("GET", "me/player", "");
        if (j == null) { playing = false; return; }
        playing = j.get("is_playing").getAsBoolean();
        JsonObject d = j.getAsJsonObject("device");
        if (d.has("volume_percent") && !d.get("volume_percent").isJsonNull()) volume = d.get("volume_percent").getAsInt();
        if (j.has("item") && !j.get("item").isJsonNull()) show(j.getAsJsonObject("item"));
    }

    public static void refresh() { if (loggedIn()) async(Spotify::update); }

    private static void command(String method, String path, String body) {
        async(() -> {
            api(method, path, body);
            status = "";
            Thread.sleep(500);
            update();
        });
    }

    public static void toggle() { command("PUT", playing ? "me/player/pause" : "me/player/play", ""); }
    public static void next() { command("POST", "me/player/next", ""); }
    public static void previous() { command("POST", "me/player/previous", ""); }
    public static void changeVolume(int d) {
        volume = Math.max(0, Math.min(100, volume + d));
        command("PUT", "me/player/volume?volume_percent=" + volume, "");
    }

    /** Busca una canción y reproduce el primer resultado. */
    public static void search(String query) {
        if (query.isBlank()) return;
        async(() -> {
            JsonArray items = api("GET", "search?type=track&limit=1&q=" + enc(query), "")
                .getAsJsonObject("tracks").getAsJsonArray("items");
            if (items.isEmpty()) { status = "Sin resultados"; return; }
            String uri = items.get(0).getAsJsonObject().get("uri").getAsString();
            command("PUT", "me/player/play", "{\"uris\":[\"" + uri + "\"]}");
        });
    }
}
