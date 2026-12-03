import com.sun.net.httpserver.HttpServer; // ブラウザからの要求を受けて返事をする仕組み（HttpServer）を使います。
import java.io.IOException; // 読み書きに失敗したときの例外を扱います。
import java.net.InetSocketAddress; // 通信の窓口となる番号（ポート）を指定するために使います。
import java.net.URLDecoder; // 入力欄から送られた文字を元に戻すために使います。
import java.nio.charset.StandardCharsets; // 文字の表し方に UTF-8 を指定するために使います。
import java.nio.file.Files; // ファイルの読み書きと置き換えに使います。
import java.nio.file.NoSuchFileException; // 保存ファイルがまだない場合を判別します。
import java.nio.file.Path; // ファイルの場所を指定するために使います。
import java.nio.file.StandardCopyOption; // 一時ファイルをまとめて置き換えるために使います。
import java.util.List; // 項目を順番に並べて扱うために使います。
import java.util.ArrayList; // 項目をあとから追加できる一覧を作るために使います。
public class App { // プログラムをまとめるクラス（コードのまとまり）です。
    static List<Todo> todos = new ArrayList<>(); // ★変更 Todo をまとめて覚えておく一覧です。
    static long nextId = 1; // 保存済みの番号より大きい番号を次の Todo に付けます。

    public static void main(String[] args) throws Exception { // 最初に実行する処理です。問題が起きたら Java に知らせます。
        load(); // HTTP サーバーを作る前に保存済みの Todo を読み込みます。
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0); // 8080 番で待ち受けるサーバーを用意します。
        server.createContext("/", exchange -> { // 「/」に来た要求への返事の仕方を、ここに直接書きます。
            String path = exchange.getRequestURI().getPath(); // アクセスされたパス（アドレスの /hello などの部分）を取り出します。
            String method = exchange.getRequestMethod(); // ページを開く GET か、入力を送る POST かを取り出します。
            String message;
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8"); // 普通の文章で、文字の表し方は UTF-8 だと伝えます。
            if (path.equals("/add") && method.equals("POST")) { // 「/add」に入力が送られたかを調べます。
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8); // 送られた中身を UTF-8 で読み取ります。
                String value = body.substring(5); // 先頭の「todo=」の5文字を飛ばして、入力された部分を取り出します。
                String title = URLDecoder.decode(value, StandardCharsets.UTF_8); // ★変更 入力された文字を元に戻し、やることの名前にします。
                if (!title.isEmpty()) { // ★変更 名前が空でないときだけ追加します。
                    long followingId = Math.incrementExact(nextId); // 番号が long の範囲を超える前に止めます。
                    Todo todo = new Todo(nextId, title); // 今の番号と名前で Todo を作ります。
                    todos.add(todo); // 新しい Todo を一覧に追加します。
                    try { // 追加した一覧の保存を試します。
                        save(); // 追加後の一覧を保存します。
                    } catch (IOException e) { // 保存に失敗した場合を扱います。
                        todos.remove(todo); // 保存前の一覧に戻します。
                        exchange.sendResponseHeaders(500, -1); // 保存エラーをブラウザに伝えます。
                        exchange.close(); // エラーへの返事を終えます。
                        return; // 追加成功時の処理を飛ばします。
                    } // 保存エラーの処理はここまでです。
                    nextId = followingId; // 保存できたら次の番号に進めます。
                } // 追加するかどうかの処理はここまでです。
                exchange.getResponseHeaders().set("Location", "/"); // ブラウザに次に開く場所を伝えます。
                exchange.sendResponseHeaders(303, -1); // 本文を付けず、指定した場所を開くようブラウザに伝えます。
                exchange.close(); // ブラウザへの返事を終えます。
                return; // ここでこのアクセスへの処理を終えます。
            } else if (path.equals("/done") && method.equals("GET")) { // ★追加 「完了」のリンクが開かれたときの処理です。
                String query = exchange.getRequestURI().getQuery(); // ★追加 アドレスの「?」の後ろを取り出します。
                if (query != null && query.startsWith("id=") && query.length() > 3) { // ★追加 「id=」の後ろに文字があるかを調べます。
                    try { // ★追加 番号への変換を試します。
                        long id = Long.parseLong(query.substring(3)); // 「id=」の後ろを Todo の番号に変えます。
                        for (Todo todo : todos) { // ★追加 一覧の Todo を1件ずつ見ます。
                            if (todo.getId() == id && !todo.isDone()) { // 指定された未完了の Todo を探します。
                                todo.setDone(true); // ★追加 この Todo を完了にします。
                                try { // 完了にした一覧の保存を試します。
                                    save(); // 完了後の一覧を保存します。
                                } catch (IOException e) { // 保存に失敗した場合を扱います。
                                    todo.setDone(false); // 保存前の完了状態に戻します。
                                    exchange.sendResponseHeaders(500, -1); // 保存エラーをブラウザに伝えます。
                                    exchange.close(); // エラーへの返事を終えます。
                                    return; // 完了成功時の処理を飛ばします。
                                } // 保存エラーの処理はここまでです。
                                break; // ★追加 一致する1件が見つかったので、繰り返しを終えます。
                            } // ★追加 番号が一致したときの処理はここまでです。
                        } // ★追加 一覧を調べる処理はここまでです。
                    } catch (NumberFormatException e) { // ★追加 整数に変えられないときは、何も変えません。
                    } // ★追加 番号を使った処理はここまでです。
                } // ★追加 番号の指定があるときの処理はここまでです。
                exchange.getResponseHeaders().set("Location", "/"); // ★追加 次に開く場所を一覧に指定します。
                exchange.sendResponseHeaders(303, -1); // ★追加 指定した場所を開くようブラウザに伝えます。
                exchange.close(); // ★追加 ブラウザへの返事を終えます。
                return; // ★追加 ここでこのアクセスへの処理を終えます。
            } else if (path.equals("/delete") && method.equals("GET")) { // ★追加 「削除」のリンクが開かれたときの処理です。
                String query = exchange.getRequestURI().getQuery(); // ★追加 アドレスの「?」の後ろを取り出します。
                if (query != null && query.startsWith("id=") && query.length() > 3) { // ★追加 「id=」の後ろに文字があるかを調べます。
                    try { // ★追加 番号への変換を試します。
                        long id = Long.parseLong(query.substring(3)); // 「id=」の後ろを Todo の番号に変えます。
                        for (int index = 0; index < todos.size(); index++) { // 一覧を先頭から調べます。
                            if (todos.get(index).getId() == id) { // 指定された番号の Todo を見つけます。
                                Todo removed = todos.remove(index); // 見つかった Todo を一覧から取り除きます。
                                try { // 削除後の一覧の保存を試します。
                                    save(); // 削除後の一覧を保存します。
                                } catch (IOException e) { // 保存に失敗した場合を扱います。
                                    todos.add(index, removed); // 取り除いた Todo を元の位置に戻します。
                                    exchange.sendResponseHeaders(500, -1); // 保存エラーをブラウザに伝えます。
                                    exchange.close(); // エラーへの返事を終えます。
                                    return; // 削除成功時の処理を飛ばします。
                                } // 保存エラーの処理はここまでです。
                                break; // 指定された Todo の処理が終わったので探索を終えます。
                            } // 番号が一致したときの処理はここまでです。
                        } // 一覧を調べる処理はここまでです。
                    } catch (NumberFormatException e) { // ★追加 整数に変えられないときは、何も変えません。
                    } // ★追加 番号を使った処理はここまでです。
                } // ★追加 番号の指定があるときの処理はここまでです。
                exchange.getResponseHeaders().set("Location", "/"); // ★追加 次に開く場所を一覧に指定します。
                exchange.sendResponseHeaders(303, -1); // ★追加 指定した場所を開くようブラウザに伝えます。
                exchange.close(); // ★追加 ブラウザへの返事を終えます。
                return; // ★追加 ここでこのアクセスへの処理を終えます。
            } else if (path.equals("/")) { // トップページを開いたかを調べます。
                String html = "<!doctype html><html lang='ja'><head><meta charset='UTF-8'>";
                html += "<meta name='viewport' content='width=device-width, initial-scale=1'>"; // スマートフォンでも画面の幅に合わせます。
                html += "<title>わたしのTodo</title>"; // ブラウザのタブに表示する名前です。
                html += "<style>body { max-width: 40rem; margin: 2rem auto; padding: 0 1rem; } h1 { font-size: 1.5rem; }</style>";
                html += "</head><body><h1>わたしのTodo</h1>"; // ページに見出しを表示します。
                html += "<form method='post' action='/add'><input name='todo'><button>追加</button></form>"; // 入力欄と追加ボタンを作ります。
                if (todos.isEmpty()) { // 一覧にやることが1件もないかを調べます。
                    html += "<p>やることは、いまゼロです</p>";
                } else {
                    html += "<ul>"; // 入力欄の下に箇条書きの始まりを書きます。
                    for (Todo todo : todos) { // ★変更 一覧から Todo を1件ずつ取り出します。
                        String mark = ""; // ★変更 最初は印を空にしておきます。
                        if (todo.isDone()) { // ★変更 終わった Todo かを調べます。
                            mark = " ✔"; // ★変更 終わっていたら印を付けます。
                        } // ★変更 印を決める処理はここまでです。
                        html += "<li>" + todo.getTitle() + mark + " <a href='/done?id=" + todo.getId() + "'>完了</a> <a href='/delete?id=" + todo.getId() + "'>削除</a></li>"; // ★追加 名前と印に、Todo の番号を入れた完了・削除のリンクを添えます。
                    } // すべての項目を足したら繰り返しを終えます。
                    html += "</ul>"; // 箇条書きの終わりを書きます。
                }
                html += "</body></html>";
                message = html; // 組み立てた箇条書きを返す文章にします。
                exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8"); // ブラウザに HTML として表示し、文字を UTF-8 で読むよう伝えます。
            } else { // ★変更 「/add」への送信にも「/」にも当てはまらないときの返事です。
                message = "ページが見つかりません";
            }
            byte[] body = message.getBytes("UTF-8"); // 文字を UTF-8 のルールで、送信用のデータに変えます。
            exchange.sendResponseHeaders(200, body.length); // 成功を表す番号（200）と、送るデータの長さを伝えます。
            exchange.getResponseBody().write(body); // 文章のデータをブラウザへ送ります。
            exchange.getResponseBody().close(); // 文章を送り終えたことを伝えます。
        }); // 「/」に来た要求への処理はここまでです。
        server.start(); // ブラウザからの要求の待ち受けを始めます。
        System.out.println("サーバー起動: http://localhost:8080 （止めるときは Ctrl+C）"); // ターミナル（コマンドを入力する画面）に起動を知らせます。
    } // 最初に実行する処理はここまでです。

    static void save() throws IOException { // 一覧を UTF-8 の CSV ファイルに保存します。
        List<String> lines = new ArrayList<>(); // Todo 1件につき1行を用意します。
        for (Todo todo : todos) { // 一覧の Todo を順に取り出します。
            String title = todo.getTitle(); // 保存するタイトルを取り出します。
            String escaped = title.replace("\\", "\\\\").replace("\r", "\\r").replace("\n", "\\n"); // バックスラッシュと改行を1行で表せる形にします。
            if (!escaped.equals(title) || title.contains(",") || title.contains("\"")) { // 特殊文字のあるタイトルを引用符で囲みます。
                escaped = "\"" + escaped.replace("\"", "\"\"") + "\""; // タイトル内の引用符は2つ重ねます。
            } // タイトルを CSV 用に整え終えます。
            lines.add(todo.getId() + "," + (todo.isDone() ? "1" : "0") + "," + escaped); // 番号、完了状態、タイトルを1行にまとめます。
        } // 一覧の全件を行に変換し終えます。
        Path file = Path.of("todos.csv").toAbsolutePath(); // 起動ディレクトリの保存先を指定します。
        Path temp = Files.createTempFile(file.getParent(), "todos-", ".tmp"); // 保存先と同じディレクトリに一時ファイルを作ります。
        try { // 全件の書き込みと保存先の置き換えを試します。
            Files.write(temp, lines, StandardCharsets.UTF_8); // 一時ファイルに全件を UTF-8 で書き込みます。
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); // 書けたファイルを保存先に置き換えます。
        } finally { // 書き込みや置き換えが失敗しても実行します。
            Files.deleteIfExists(temp); // 残っている一時ファイルを片づけます。
        } // 一時ファイルの処理はここまでです。
    } // 保存処理はここまでです。

    static void load() throws IOException { // 起動時に保存ファイルから一覧を復元します。
        List<String> lines; // ファイルから読み込んだ行を受け取ります。
        try { // 保存ファイルの読み込みを試します。
            lines = Files.readAllLines(Path.of("todos.csv"), StandardCharsets.UTF_8); // UTF-8 で全行を読み込みます。
        } catch (NoSuchFileException e) { // 保存ファイルがまだない場合を扱います。
            return; // 空の一覧で起動します。
        } // ファイルの読み込みはここまでです。
        long maxId = 0; // 空のファイルなら次の番号が1になるようにします。
        for (String line : lines) { // 保存された Todo を1行ずつ復元します。
            String[] fields = line.split(",", 3); // 最初の2つのカンマで番号、完了状態、タイトルに分けます。
            if (fields.length != 3 || !(fields[1].equals("0") || fields[1].equals("1"))) { // 列数と完了状態を確認します。
                throw new IOException("todos.csv に無効な行があります: " + line); // 行の形式が違う場合は起動を止めます。
            } // 行の形式の確認はここまでです。
            long id = Long.parseLong(fields[0]); // 保存された番号を整数に戻します。
            String title = fields[2]; // 保存されたタイトルを取り出します。
            if (title.length() >= 2 && title.startsWith("\"") && title.endsWith("\"")) { // 引用符で囲まれたタイトルかを調べます。
                title = title.substring(1, title.length() - 1).replace("\"\"", "\"").translateEscapes(); // 引用符と改行の表記を元に戻します。
            } // タイトルの復元はここまでです。
            Todo todo = new Todo(id, title); // 元の番号とタイトルで Todo を作ります。
            todo.setDone(fields[1].equals("1")); // 保存された完了状態を設定します。
            todos.add(todo); // 復元した Todo を一覧に加えます。
            maxId = Math.max(maxId, id); // 読み込んだ番号の最大値を覚えておきます。
        } // 一覧の全件を復元し終えます。
        nextId = Math.incrementExact(maxId); // 次の追加には最大の番号より1大きい番号を使います。
    } // 読み込み処理はここまでです。
} // App クラスはここまでです。

class Todo { // ★変更 1件分の番号、やること、完了状態をまとめます。
    private final long id; // Todo の番号です。
    private final String title; // ★変更 やることの名前です。
    private boolean done; // ★変更 終わったかどうかを覚えます。

    Todo(long id, String title) { // 新しく作るときに番号と名前を受け取ります。
        this.id = id; // ★変更 受け取った番号を覚えます。
        this.title = title; // ★変更 受け取った名前を覚えます。
        this.done = false; // ★変更 最初は終わっていない状態にします。
    } // ★変更 新しく作るときの設定はここまでです。

    long getId() { // 番号を読み出します。
        return id; // ★変更 覚えている番号を返します。
    } // ★変更 番号を読み出す処理はここまでです。

    String getTitle() { // ★変更 名前を読み出します。
        return title; // ★変更 覚えている名前を返します。
    } // ★変更 名前を読み出す処理はここまでです。

    boolean isDone() { // ★変更 終わったかどうかを読み出します。
        return done; // ★変更 覚えている完了状態を返します。
    } // ★変更 完了状態を読み出す処理はここまでです。

    void setDone(boolean done) { // ★変更 完了状態の新しい値を受け取ります。
        this.done = done; // ★変更 受け取った値で完了状態を書き換えます。
    } // ★変更 完了状態を書き換える処理はここまでです。
} // ★変更 Todo をまとめる部分はここまでです。
