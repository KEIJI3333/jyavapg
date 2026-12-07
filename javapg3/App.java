package javapg3;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class App {
    private static final int PORT = 8080;
    private static final int XP_PER_TASK = 10;
    private static final int XP_PER_LEVEL = 100;

    // 同じ位置にある番号、名前、完了状態が一つのタスクを表す。
    private static final List<Integer> taskIds = new ArrayList<>();
    private static final List<String> taskTitles = new ArrayList<>();
    private static final List<Boolean> taskCompleted = new ArrayList<>();
    private static int nextId = 1;
    private static int totalXp = 0;

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        server.createContext("/", App::handleRequest);
        server.start();
        System.out.println("クエスト手帳: http://localhost:" + PORT + "/ （停止するときは Control + C）");
    }

    private static void handleRequest(HttpExchange exchange) throws IOException {
        try {
            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();

            if (path.equals("/")) {
                if (method.equals("GET")) {
                    sendPage(exchange, 200, buildPage());
                } else {
                    exchange.getResponseHeaders().set("Allow", "GET");
                    exchange.sendResponseHeaders(405, -1);
                }
                return;
            }

            if (!path.equals("/add") && !path.equals("/done") && !path.equals("/delete")) {
                exchange.sendResponseHeaders(404, -1);
                return;
            }

            if (!method.equals("POST")) {
                exchange.getResponseHeaders().set("Allow", "POST");
                exchange.sendResponseHeaders(405, -1);
                return;
            }

            try {
                if (path.equals("/add")) {
                    String title = readFormValue(exchange, "title").trim();
                    if (title.isEmpty()) {
                        sendPage(exchange, 400, "<p>タスク名を入力してください。</p><a href='/'>戻る</a>");
                        return;
                    }
                    taskIds.add(nextId++);
                    taskTitles.add(title);
                    taskCompleted.add(false);
                } else {
                    int id = Integer.parseInt(readFormValue(exchange, "id"));
                    int position = taskIds.indexOf(id);
                    if (position >= 0) {
                        if (path.equals("/delete")) {
                            taskIds.remove(position);
                            taskTitles.remove(position);
                            taskCompleted.remove(position);
                        } else if (!taskCompleted.get(position)) {
                            taskCompleted.set(position, true);
                            totalXp += XP_PER_TASK;
                        }
                    }
                }
            } catch (IllegalArgumentException e) {
                sendPage(exchange, 400, "<p>フォームの入力を読み取れませんでした。</p><a href='/'>戻る</a>");
                return;
            }

            // 更新後は一覧へ戻り、ブラウザの再読み込みでフォームを再送しない。
            exchange.getResponseHeaders().set("Location", "/");
            exchange.sendResponseHeaders(303, -1);
        } finally {
            exchange.close();
        }
    }

    private static String readFormValue(HttpExchange exchange, String name) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        String prefix = name + "=";
        for (String field : body.split("&")) {
            if (field.startsWith(prefix)) {
                return URLDecoder.decode(field.substring(prefix.length()), StandardCharsets.UTF_8);
            }
        }
        throw new IllegalArgumentException("フォーム項目がありません");
    }

    private static void sendPage(HttpExchange exchange, int status, String html) throws IOException {
        byte[] response = html.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.sendResponseHeaders(status, response.length);
        exchange.getResponseBody().write(response);
    }

    private static String buildPage() {
        int level = 1 + totalXp / XP_PER_LEVEL;
        int levelXp = totalXp % XP_PER_LEVEL;

        StringBuilder html = new StringBuilder(
                "<!doctype html><html lang='ja'><head><meta charset='UTF-8'>"
                + "<meta name='viewport' content='width=device-width, initial-scale=1'>"
                + "<title>クエスト手帳</title><style>"
                + "body { margin: 0; color: #f6eddb; font-family: system-ui, sans-serif;"
                + "background: radial-gradient(ellipse at top, #32304c, #12121e 70%); min-height: 100vh; }"
                + "main { max-width: 42rem; margin: auto; padding: 2rem 1rem; }"
                + "h1, h2 { font-family: Georgia, serif; color: #f5d282; margin-top: 0; }"
                + "h1 { text-align: center; font-size: 2.25rem; }"
                + "h2 { font-size: 1.25rem; }"
                + "section { background: #222235; border: 3px double #a98b55; border-radius: .5rem;"
                + "padding: 1.25rem; margin-bottom: 1rem; box-shadow: 0 .4rem 1rem #10101a; }"
                + ".stats, .add, li, .actions { display: flex; gap: .75rem; align-items: center; flex-wrap: wrap; }"
                + ".stats, li { justify-content: space-between; }"
                + "progress { width: 100%; height: 1rem; accent-color: #e6b75f; margin-top: .65rem; }"
                + "input, button { font: inherit; padding: .55rem .75rem; border-radius: .3rem; }"
                + "input { flex: 1; min-width: 0; color: inherit; background: #171725; border: 1px solid #a98b55; }"
                + "button { border: 1px solid #efcb80; background: #ebc572; color: #21172a; cursor: pointer; }"
                + ".delete { background: transparent; color: #f6cecb; border-color: #ad737d; }"
                + "ul { list-style: none; margin: 0; padding: 0; }"
                + "li { padding: .75rem 0; border-top: 1px solid #56506a; }"
                + ".task-title { flex: 1 1 12rem; min-width: 0; overflow-wrap: anywhere; }"
                + ".completed .task-title { text-decoration: line-through; color: #cbc3d5; }"
                + ".status { color: #d5e5ac; }"
                + "</style></head><body><main><h1>クエスト手帳</h1>");

        html.append("<section><h2>冒険者のステータス</h2><div class='stats'><strong>レベル ")
                .append(level).append("</strong><span>累計経験値 ").append(totalXp)
                .append(" XP</span></div><label for='xp'>次のレベルへの進捗 ")
                .append(levelXp).append(" / ").append(XP_PER_LEVEL)
                .append(" XP</label><progress id='xp' value='").append(levelXp)
                .append("' max='").append(XP_PER_LEVEL).append("'></progress></section>");

        html.append("<section><h2>クエストを追加</h2>"
                + "<form class='add' method='post' action='/add'>"
                + "<label for='title'>タスク名</label>"
                + "<input id='title' name='title' required>"
                + "<button type='submit'>追加</button></form></section>"
                + "<section><h2>クエスト一覧</h2>");

        if (taskIds.isEmpty()) {
            html.append("<p>クエストはまだありません。</p>");
        } else {
            html.append("<ul>");
            for (int position = 0; position < taskIds.size(); position++) {
                int id = taskIds.get(position);
                boolean completed = taskCompleted.get(position);
                html.append(completed ? "<li class='completed'>" : "<li>");
                html.append("<span class='task-title'>").append(escapeHtml(taskTitles.get(position)))
                        .append("</span><div class='actions'>");
                if (completed) {
                    html.append("<span class='status'>完了済み</span>");
                } else {
                    html.append("<form method='post' action='/done'>"
                            + "<input type='hidden' name='id' value='").append(id)
                            .append("'><button type='submit'>完了</button></form>");
                }
                html.append("<form method='post' action='/delete'>"
                        + "<input type='hidden' name='id' value='").append(id)
                        .append("'><button class='delete' type='submit'>削除</button></form></div></li>");
            }
            html.append("</ul>");
        }
        return html.append("</section></main></body></html>").toString();
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }
}
