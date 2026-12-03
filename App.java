import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer; // ブラウザからの要求を受けて返事をする仕組み（HttpServer）を使います。
import java.io.IOException; // 読み書きに失敗したときの例外を扱います。
import java.net.InetSocketAddress; // 通信の窓口となる番号（ポート）を指定するために使います。
import java.net.URLDecoder; // 入力欄から送られた文字を元に戻すために使います。
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets; // 文字の表し方に UTF-8 を指定するために使います。
import java.nio.file.Files; // ファイルの読み書きと置き換えに使います。
import java.nio.file.NoSuchFileException; // 保存ファイルがまだない場合を判別します。
import java.nio.file.Path; // ファイルの場所を指定するために使います。
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List; // 項目を順番に並べて扱うために使います。
import java.util.ArrayList; // 項目をあとから追加できる一覧を作るために使います。
import java.util.Comparator;
import java.util.stream.Collectors;
public class App { // Todo アプリのサーバーとデータベース処理をまとめます。
    private static final String DATABASE_URL = "jdbc:sqlite:todos.db"; // 起動ディレクトリを基準に保存先を指定します。
    private static final String PAGE_START = "<!doctype html><html lang='ja'><head><meta charset='UTF-8'>"
            + "<meta name='viewport' content='width=device-width, initial-scale=1'>"
            + "<title>わたしのTodo</title>"
            + "<style>body { max-width: 40rem; margin: 2rem auto; padding: 0 1rem; } h1 { font-size: 1.5rem; } ul { max-width: 36rem; margin: 1rem 0; padding-left: 1.5rem; font-size: 1rem; } li { margin: 0.35rem 0; }</style>"
            + "</head><body><h1>わたしのTodo</h1>";

    public static void main(String[] args) throws Exception {
        initializeDatabase(); // サーバーを起動する前にテーブルを用意します。
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/", exchange -> {
            try (exchange) {
                try {
                    handleRequest(exchange);
                } catch (SQLException e) {
                    System.err.println("Todo のデータベース操作に失敗しました: " + e.getMessage());
                    exchange.sendResponseHeaders(500, -1);
                }
            }
        });
        server.createContext("/api/todos", exchange -> { // Todo 一覧の API を登録します。
            try (exchange) { // 応答が終わったら通信を閉じます。
                if (!"/api/todos".equals(exchange.getRequestURI().getRawPath())) { // パスが完全に一致するか確認します。
                    exchange.sendResponseHeaders(404, -1); // 別のパスには 404 を返します。
                    return; // 応答処理を終えます。
                } // パスの確認を終えます。
                if (!"GET".equals(exchange.getRequestMethod())) { // HTTP メソッドを確認します。
                    exchange.getResponseHeaders().set("Allow", "GET"); // 利用できるメソッドを伝えます。
                    exchange.sendResponseHeaders(405, -1); // GET 以外には 405 を返します。
                    return; // 応答処理を終えます。
                } // メソッドの確認を終えます。
                List<Todo> todos; // SQLite から取得した一覧を受け取ります。
                try { // 一覧の取得を試します。
                    todos = readTodos(); // 画面と同じ読み出し処理で全件を取得します。
                } catch (SQLException e) { // データベースから取得できなかった場合を扱います。
                    System.err.println("Todo の一覧取得に失敗しました: " + e.getMessage()); // エラーの詳細をサーバーに記録します。
                    exchange.sendResponseHeaders(500, -1); // クライアントにサーバーエラーを返します。
                    return; // 応答処理を終えます。
                } // 一覧の取得を終えます。
                StringBuilder json = new StringBuilder("["); // JSON 配列を開きます。
                for (Todo todo : todos) { // Todo を1件ずつ配列に加えます。
                    if (json.length() > 1) { // 2件目以降かを調べます。
                        json.append(','); // 要素の間にカンマを入れます。
                    } // カンマの処理を終えます。
                    json.append("{\"title\":\"").append(escapeJson(todo.getTitle())); // エスケープしたタイトルを書きます。
                    json.append("\",\"done\":").append(todo.isDone()).append('}'); // 完了状態を真偽値として書きます。
                } // 全件の変換を終えます。
                byte[] body = json.append(']').toString().getBytes(StandardCharsets.UTF_8); // 配列を閉じて UTF-8 に変換します。
                exchange.getResponseHeaders().set("Content-Type", "application/json"); // JSON のメディアタイプを指定します。
                exchange.sendResponseHeaders(200, body.length); // 成功の状態コードと本文のバイト数を返します。
                exchange.getResponseBody().write(body); // JSON 本文を送ります。
            } // 通信を閉じます。
        }); // API の登録を終えます。
        server.start();
        System.out.println("サーバー起動: http://localhost:8080 （止めるときは Ctrl+C）");
    }

    private static String escapeJson(String value) { // JSON 文字列の中に置ける形に変換します。
        StringBuilder escaped = new StringBuilder(); // 変換した文字を順にためます。
        for (int i = 0; i < value.length(); i++) { // 文字列を先頭から調べます。
            char c = value.charAt(i); // 現在の文字を取り出します。
            switch (c) { // 文字ごとに必要な変換を選びます。
                case '"' -> escaped.append("\\\""); // 二重引用符をエスケープします。
                case '\\' -> escaped.append("\\\\"); // バックスラッシュをエスケープします。
                case '\n' -> escaped.append("\\n"); // 改行をエスケープします。
                case '\r' -> escaped.append("\\r"); // 復帰をエスケープします。
                case '\t' -> escaped.append("\\t"); // タブをエスケープします。
                default -> { // 残りの文字を処理します。
                    if (c < 0x20) { // 残りの制御文字かを確認します。
                        escaped.append(String.format("\\u%04x", (int) c)); // 制御文字を Unicode エスケープで表します。
                    } else { // 日本語などはそのまま使えます。
                        escaped.append(c); // 文字をそのまま加えます。
                    } // 制御文字の判定を終えます。
                } // 残りの文字の処理を終えます。
            } // 現在の文字の変換を終えます。
        } // 全文字の変換を終えます。
        return escaped.toString(); // エスケープした文字列を返します。
    } // 文字列の変換を終えます。

    private static void handleRequest(HttpExchange exchange) throws IOException, SQLException {
        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();
        if (path.equals("/edit") && (method.equals("GET") || method.equals("POST"))) {
            handleEdit(exchange, method);
            return;
        }
        if (path.equals("/delete-completed") && method.equals("POST")) {
            String confirmation = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            if (confirmation.equals("confirm=yes")) {
                try (Connection db = openDatabase(); Statement sql = db.createStatement()) {
                    sql.executeUpdate("DELETE FROM todos WHERE done = 1"); // 表示条件にかかわらず、完了済みだけを削除します。
                }
            }
            exchange.getResponseHeaders().set("Location", "/");
            exchange.sendResponseHeaders(303, -1);
            return;
        }
        if (path.equals("/add") && method.equals("POST")) {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String title = "";
            String dueDate = "";
            String category = "";
            for (String field : body.split("&")) {
                if (field.startsWith("todo=")) {
                    title = URLDecoder.decode(field.substring("todo=".length()), StandardCharsets.UTF_8);
                } else if (field.startsWith("dueDate=")) {
                    dueDate = URLDecoder.decode(field.substring("dueDate=".length()), StandardCharsets.UTF_8);
                } else if (field.startsWith("category=")) {
                    category = URLDecoder.decode(field.substring("category=".length()), StandardCharsets.UTF_8).strip();
                }
            }
            if (!title.isEmpty()) {
                if (!dueDate.isEmpty()) {
                    try {
                        dueDate = LocalDate.parse(dueDate).toString(); // 実在する日付を ISO 形式で保存します。
                    } catch (DateTimeParseException e) {
                        byte[] message = "有効な締め切り日を入力してください。".getBytes(StandardCharsets.UTF_8);
                        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
                        exchange.sendResponseHeaders(400, message.length);
                        exchange.getResponseBody().write(message);
                        return;
                    }
                }
                try (Connection db = openDatabase();
                     PreparedStatement insert = db.prepareStatement("INSERT INTO todos (title, due_date, category) VALUES (?, ?, ?)")) {
                    insert.setString(1, title); // 入力されたタイトルを SQL の値として渡します。
                    insert.setString(2, dueDate.isEmpty() ? null : dueDate); // 日付が空なら SQLite には NULL を保存します。
                    insert.setString(3, category.isEmpty() ? null : category); // カテゴリが空なら未分類として保存します。
                    insert.executeUpdate(); // SQLite が ID を割り当てます。
                }
            }
            exchange.getResponseHeaders().set("Location", "/");
            exchange.sendResponseHeaders(303, -1);
            return;
        }
        if (method.equals("GET") && (path.equals("/done") || path.equals("/delete"))) {
            String query = exchange.getRequestURI().getQuery();
            if (query != null && query.startsWith("id=") && query.length() > 3) {
                try {
                    long id = Long.parseLong(query.substring(3));
                    String sql = path.equals("/done")
                            ? "UPDATE todos SET done = 1 WHERE id = ?"
                            : "DELETE FROM todos WHERE id = ?";
                    try (Connection db = openDatabase(); PreparedStatement change = db.prepareStatement(sql)) {
                        change.setLong(1, id);
                        change.executeUpdate(); // 指定された ID の Todo を完了または削除します。
                    }
                } catch (NumberFormatException e) { // 番号に変換できない場合は一覧に戻ります。
                }
            }
            exchange.getResponseHeaders().set("Location", "/");
            exchange.sendResponseHeaders(303, -1);
            return;
        }

        String message;
        if (path.equals("/delete-completed") && method.equals("GET")) {
            message = PAGE_START + "<h2>完了済みを一括削除</h2><p>完了済みの Todo をすべて削除しますか？</p>"
                    + "<form method='post' action='/delete-completed'>"
                    + "<button type='submit' name='confirm' value='yes'>OK</button> <a href='/'>キャンセル</a></form></body></html>";
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        } else if (path.equals("/") || (path.equals("/search") && method.equals("GET"))) {
            List<Todo> todos = readTodos(); // 一覧を表示するたびに SQLite から全件を取得します。
            String query = exchange.getRequestURI().getRawQuery(); // URL の「?」以降から検索キーワードや表示条件を受け取ります。
            String filter = "all";
            String sort = "new";
            String keyword = "";
            String categoryFilter = null; // 指定がなければすべてのカテゴリを表示します。
            if (query != null) {
                for (String parameter : query.split("&")) {
                    switch (parameter) {
                        case "filter=active" -> filter = "active";
                        case "filter=done" -> filter = "done";
                        case "filter=all" -> filter = "all";
                        case "sort=name" -> sort = "name";
                        case "sort=new" -> sort = "new";
                        default -> {
                            if (parameter.startsWith("q=")) {
                                keyword = URLDecoder.decode(parameter.substring(2), StandardCharsets.UTF_8);
                            } else if (parameter.startsWith("category=")) {
                                categoryFilter = URLDecoder.decode(parameter.substring("category=".length()), StandardCharsets.UTF_8);
                            }
                        }
                    }
                }
            }
            List<Todo> visibleTodos = switch (filter) {
                case "active" -> todos.stream().filter(todo -> !todo.isDone()).collect(Collectors.toCollection(ArrayList::new));
                case "done" -> todos.stream().filter(Todo::isDone).collect(Collectors.toCollection(ArrayList::new));
                default -> new ArrayList<>(todos);
            };
            String searchKeyword = keyword;
            visibleTodos.removeIf(todo -> !todo.getTitle().contains(searchKeyword)); // 空欄なら全タイトルが一致します。
            String selectedCategory = categoryFilter;
            if (selectedCategory != null) {
                visibleTodos.removeIf(todo -> selectedCategory.isEmpty()
                        ? todo.getCategory() != null : !selectedCategory.equals(todo.getCategory()));
            }
            Comparator<Todo> order = sort.equals("name")
                    ? Comparator.comparing(Todo::getTitle)
                    : Comparator.comparingLong(Todo::getId).reversed();
            visibleTodos.sort(order); // 画面に表示する一覧だけを並べ替えます。
            long doneCount = todos.stream().filter(Todo::isDone).count(); // 絞り込み前の全件から完了数を数えます。
            String html = PAGE_START;
            html += "<form method='post' action='/add'><input name='todo'> "
                    + "<label>締め切り日 <input type='date' name='dueDate'></label> "
                    + "<label>カテゴリ <input name='category'></label> <button>追加</button></form>";
            html += "<form method='get' action='/search'><label>キーワード <input type='search' name='q' value=\""
                    + escapeHtml(searchKeyword).replace("\"", "&quot;") + "\"></label> "
                    + "<input type='hidden' name='filter' value='" + filter + "'><input type='hidden' name='sort' value='" + sort + "'>";
            if (selectedCategory != null) {
                html += "<input type='hidden' name='category' value=\"" + escapeHtml(selectedCategory).replace("\"", "&quot;") + "\">";
            }
            html += "<button>検索</button></form>";
            String listUrl = searchKeyword.isEmpty() ? "/?" : "/search?q=" + URLEncoder.encode(searchKeyword, StandardCharsets.UTF_8) + "&amp;";
            String categoryUrl = listUrl + "filter=" + filter + "&amp;sort=" + sort;
            html += "<p>カテゴリ: <a href='" + categoryUrl + "'>全部</a>";
            List<String> categories = todos.stream().map(Todo::getCategory).filter(category -> category != null)
                    .distinct().sorted().collect(Collectors.toList());
            for (String category : categories) {
                html += " <a href='" + categoryUrl + "&amp;category=" + URLEncoder.encode(category, StandardCharsets.UTF_8)
                        + "'>" + escapeHtml(category) + "</a>";
            }
            if (todos.stream().anyMatch(todo -> todo.getCategory() == null)) {
                html += " <a href='" + categoryUrl + "&amp;category='>未分類</a>";
            }
            html += "</p>";
            if (selectedCategory != null) {
                listUrl += "category=" + URLEncoder.encode(selectedCategory, StandardCharsets.UTF_8) + "&amp;";
            }
            html += "<p><a href='" + listUrl + "filter=active&amp;sort=" + sort + "'>未完了</a> <a href='" + listUrl + "filter=done&amp;sort=" + sort
                    + "'>完了</a> <a href='" + listUrl + "filter=all&amp;sort=" + sort + "'>全部</a></p>";
            html += "<p><a href='" + listUrl + "filter=" + filter + "&amp;sort=new'>新しい順</a> <a href='" + listUrl + "filter=" + filter + "&amp;sort=name'>名前順</a></p>";
            if (visibleTodos.isEmpty()) { // 表示条件に合う Todo があるかを調べます。
                html += todos.isEmpty() ? "<p>やることは、いまゼロです</p>" : "<p>該当するTodoはありません</p>";
            } else {
                html += "<ul>"; // 入力欄の下に箇条書きの始まりを書きます。
                for (Todo todo : visibleTodos) { // 表示条件に合う Todo を1件ずつ取り出します。
                    String mark = ""; // ★変更 最初は印を空にしておきます。
                    if (todo.isDone()) { // ★変更 終わった Todo かを調べます。
                        mark = " ✔"; // ★変更 終わっていたら印を付けます。
                    } // ★変更 印を決める処理はここまでです。
                    String dueDate = todo.getDueDate() == null ? "未設定" : escapeHtml(todo.getDueDate());
                    String category = todo.getCategory() == null ? "未分類" : escapeHtml(todo.getCategory());
                    html += "<li>" + escapeHtml(todo.getTitle()) + mark + "（締め切り日: " + dueDate + "、カテゴリ: " + category + "） <a href='/done?id=" + todo.getId()
                            + "'>完了</a> <a href='/delete?id=" + todo.getId() + "'>削除</a> <a href='/edit?id=" + todo.getId() + "'>編集</a></li>";
                } // すべての項目を足したら繰り返しを終えます。
                html += "</ul>"; // 箇条書きの終わりを書きます。
            }
            html += "<p>" + todos.size() + "件中" + doneCount + "件 完了</p>"; // 一覧の下に合計と完了の件数を表示します。
            html += "<form method='get' action='/delete-completed'><button type='submit'>完了済みを一括削除</button></form>";
            html += "</body></html>";
            message = html;
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        } else {
            message = "ページが見つかりません";
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
        }
        byte[] body = message.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(200, body.length);
        exchange.getResponseBody().write(body);
    }

    private static void handleEdit(HttpExchange exchange, String method) throws IOException, SQLException {
        String query = exchange.getRequestURI().getQuery();
        if (query == null || !query.startsWith("id=")) {
            exchange.sendResponseHeaders(400, -1);
            return;
        }
        long id;
        try {
            id = Long.parseLong(query.substring(3));
        } catch (NumberFormatException e) {
            exchange.sendResponseHeaders(400, -1);
            return;
        }

        if (method.equals("POST")) {
            String form = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            if (!form.startsWith("title=")) {
                exchange.sendResponseHeaders(400, -1);
                return;
            }
            String title;
            try {
                title = URLDecoder.decode(form.substring("title=".length()), StandardCharsets.UTF_8);
            } catch (IllegalArgumentException e) {
                exchange.sendResponseHeaders(400, -1);
                return;
            }
            if (title.isEmpty()) {
                exchange.sendResponseHeaders(400, -1);
                return;
            }
            try (Connection db = openDatabase();
                 PreparedStatement update = db.prepareStatement("UPDATE todos SET title = ? WHERE id = ?")) {
                update.setString(1, title);
                update.setLong(2, id);
                if (update.executeUpdate() == 0) {
                    exchange.sendResponseHeaders(404, -1);
                    return;
                }
            }
            exchange.getResponseHeaders().set("Location", "/");
            exchange.sendResponseHeaders(303, -1);
            return;
        }

        String title;
        try (Connection db = openDatabase();
             PreparedStatement select = db.prepareStatement("SELECT title FROM todos WHERE id = ?")) {
            select.setLong(1, id);
            try (ResultSet row = select.executeQuery()) {
                if (!row.next()) {
                    exchange.sendResponseHeaders(404, -1);
                    return;
                }
                title = row.getString("title");
            }
        }
        String html = PAGE_START + "<h2>Todoを編集</h2><form method='post' action='/edit?id=" + id + "'>"
                + "<label>タイトル <textarea name='title' required>\n" + escapeHtml(title) + "</textarea></label> "
                + "<button>保存</button></form><p><a href='/'>一覧に戻る</a></p></body></html>";
        byte[] body = html.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.sendResponseHeaders(200, body.length);
        exchange.getResponseBody().write(body);
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static Connection openDatabase() throws SQLException {
        return DriverManager.getConnection(DATABASE_URL); // クラスパス上の SQLite JDBC ドライバーで開きます。
    }

    private static void initializeDatabase() throws SQLException, IOException {
        try (Connection db = openDatabase(); Statement sql = db.createStatement()) {
            db.setAutoCommit(false); // テーブルの作成と CSV の取り込みをまとめて確定します。
            try {
                boolean tableExists;
                try (ResultSet rows = sql.executeQuery(
                        "SELECT 1 FROM sqlite_schema WHERE type = 'table' AND name = 'todos' COLLATE NOCASE")) {
                    tableExists = rows.next();
                }
                if (!tableExists) {
                    sql.executeUpdate("""
                            CREATE TABLE todos (
                                id INTEGER PRIMARY KEY AUTOINCREMENT,
                                done INTEGER NOT NULL DEFAULT 0 CHECK (done IN (0, 1)),
                                title TEXT NOT NULL,
                                due_date TEXT,
                                category TEXT
                            )
                            """);
                    importCsv(db);
                } else {
                    boolean hasDueDate = false;
                    boolean hasCategory = false;
                    try (ResultSet rows = sql.executeQuery("PRAGMA table_info(todos)")) {
                        while (rows.next()) {
                            String column = rows.getString("name");
                            hasDueDate |= "due_date".equalsIgnoreCase(column);
                            hasCategory |= "category".equalsIgnoreCase(column);
                        }
                    }
                    if (!hasDueDate) {
                        sql.executeUpdate("ALTER TABLE todos ADD COLUMN due_date TEXT"); // 既存の行を残したまま列だけ足します。
                    }
                    if (!hasCategory) {
                        sql.executeUpdate("ALTER TABLE todos ADD COLUMN category TEXT");
                    }
                }
                db.commit();
            } catch (SQLException | IOException | RuntimeException e) {
                db.rollback(); // 途中で失敗した場合はテーブルの作成と取り込みを取り消します。
                throw e;
            }
        }
    }

    private static void importCsv(Connection db) throws IOException, SQLException {
        List<String> lines;
        try {
            lines = Files.readAllLines(Path.of("todos.csv"), StandardCharsets.UTF_8);
        } catch (NoSuchFileException e) {
            return; // CSV がまだない場合は空のテーブルで開始します。
        }
        try (PreparedStatement insert = db.prepareStatement("INSERT INTO todos (id, done, title) VALUES (?, ?, ?)")) {
            for (String line : lines) {
                String[] fields = line.split(",", 3);
                if (fields.length != 3 || !(fields[1].equals("0") || fields[1].equals("1"))) {
                    throw new IOException("todos.csv に無効な行があります: " + line);
                }
                String title = fields[2];
                if (title.length() >= 2 && title.startsWith("\"") && title.endsWith("\"")) {
                    title = title.substring(1, title.length() - 1).replace("\"\"", "\"").translateEscapes();
                }
                insert.setLong(1, Long.parseLong(fields[0]));
                insert.setInt(2, Integer.parseInt(fields[1]));
                insert.setString(3, title);
                insert.executeUpdate();
            }
        }
    }

    private static List<Todo> readTodos() throws SQLException {
        List<Todo> todos = new ArrayList<>();
        try (Connection db = openDatabase();
             Statement sql = db.createStatement();
             ResultSet rows = sql.executeQuery("SELECT id, done, title, due_date, category FROM todos ORDER BY id")) {
            while (rows.next()) {
                Todo todo = new Todo(rows.getLong("id"), rows.getString("title"), rows.getString("due_date"), rows.getString("category"));
                todo.setDone(rows.getInt("done") == 1);
                todos.add(todo);
            }
        }
        return todos;
    }
}

class Todo { // ★変更 1件分の番号、やること、完了状態をまとめます。
    private final long id; // Todo の番号です。
    private final String title; // ★変更 やることの名前です。
    private boolean done; // ★変更 終わったかどうかを覚えます。
    private final String dueDate; // 未設定の場合は null です。
    private final String category; // 未分類の場合は null です。

    Todo(long id, String title, String dueDate, String category) {
        this.id = id; // ★変更 受け取った番号を覚えます。
        this.title = title; // ★変更 受け取った名前を覚えます。
        this.dueDate = dueDate;
        this.category = category;
        this.done = false; // ★変更 最初は終わっていない状態にします。
    } // ★変更 新しく作るときの設定はここまでです。

    long getId() { // 番号を読み出します。
        return id; // ★変更 覚えている番号を返します。
    } // ★変更 番号を読み出す処理はここまでです。

    String getTitle() { // ★変更 名前を読み出します。
        return title; // ★変更 覚えている名前を返します。
    } // ★変更 名前を読み出す処理はここまでです。

    String getDueDate() {
        return dueDate;
    }

    String getCategory() {
        return category;
    }

    boolean isDone() { // ★変更 終わったかどうかを読み出します。
        return done; // ★変更 覚えている完了状態を返します。
    } // ★変更 完了状態を読み出す処理はここまでです。

    void setDone(boolean done) { // ★変更 完了状態の新しい値を受け取ります。
        this.done = done; // ★変更 受け取った値で完了状態を書き換えます。
    } // ★変更 完了状態を書き換える処理はここまでです。
} // ★変更 Todo をまとめる部分はここまでです。
