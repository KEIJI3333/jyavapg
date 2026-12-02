import com.sun.net.httpserver.HttpServer; // ブラウザからの要求を受けて返事をする仕組み（HttpServer）を使います。
import java.net.InetSocketAddress; // 通信の窓口となる番号（ポート）を指定するために使います。
import java.net.URLDecoder; // 入力欄から送られた文字を元に戻すために使います。
import java.nio.charset.StandardCharsets; // 文字の表し方に UTF-8 を指定するために使います。
import java.util.List; // 項目を順番に並べて扱うために使います。
import java.util.ArrayList; // 項目をあとから追加できる一覧を作るために使います。
public class App { // プログラムをまとめるクラス（コードのまとまり）です。
    static List<Todo> todos = new ArrayList<>(); // ★変更 Todo をまとめて覚えておく一覧です。
    static int nextId = 1; // ★変更 次に追加する Todo に付ける番号です。

    public static void main(String[] args) throws Exception { // 最初に実行する処理です。問題が起きたら Java に知らせます。
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0); // 8080 番で待ち受けるサーバーを用意します。
        todos.add(new Todo(nextId++, "牛乳を買う")); // ★変更 番号を付けて1件目を追加します。
        Todo egg = new Todo(nextId++, "卵を買う"); // ★変更 次の番号で2件目を作ります。
        egg.setDone(true); // ★変更 2件目を完了にします。
        todos.add(egg); // ★変更 2件目を一覧に追加します。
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
                    todos.add(new Todo(nextId, title)); // ★変更 今の番号と名前で Todo を作って追加します。
                    nextId++; // ★変更 次に使う番号を1つ進めます。
                } // 追加するかどうかの処理はここまでです。
                exchange.getResponseHeaders().set("Location", "/"); // ブラウザに次に開く場所を伝えます。
                exchange.sendResponseHeaders(303, -1); // 本文を付けず、指定した場所を開くようブラウザに伝えます。
                exchange.close(); // ブラウザへの返事を終えます。
                return; // ここでこのアクセスへの処理を終えます。
            } else if (path.equals("/done") && method.equals("GET")) { // ★追加 「完了」のリンクが開かれたときの処理です。
                String query = exchange.getRequestURI().getQuery(); // ★追加 アドレスの「?」の後ろを取り出します。
                if (query != null && query.startsWith("id=") && query.length() > 3) { // ★追加 「id=」の後ろに文字があるかを調べます。
                    try { // ★追加 番号への変換を試します。
                        int id = Integer.parseInt(query.substring(3)); // ★追加 「id=」の後ろを整数に変えます。
                        for (Todo todo : todos) { // ★追加 一覧の Todo を1件ずつ見ます。
                            if (todo.getId() == id) { // ★追加 番号が一致するかを調べます。
                                todo.setDone(true); // ★追加 この Todo を完了にします。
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
                        int id = Integer.parseInt(query.substring(3)); // ★追加 「id=」の後ろを整数に変えます。
                        todos.remove(0); // ★追加 番号が一致する Todo を一覧から取り除きます。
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
} // App クラスはここまでです。

class Todo { // ★変更 1件分の番号、やること、完了状態をまとめます。
    private final int id; // ★変更 Todo の番号です。
    private final String title; // ★変更 やることの名前です。
    private boolean done; // ★変更 終わったかどうかを覚えます。

    Todo(int id, String title) { // ★変更 新しく作るときに番号と名前を受け取ります。
        this.id = id; // ★変更 受け取った番号を覚えます。
        this.title = title; // ★変更 受け取った名前を覚えます。
        this.done = false; // ★変更 最初は終わっていない状態にします。
    } // ★変更 新しく作るときの設定はここまでです。

    int getId() { // ★変更 番号を読み出します。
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
