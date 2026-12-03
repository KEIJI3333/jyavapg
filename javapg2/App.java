package javapg2;
import com.sun.net.httpserver.HttpServer; // ブラウザからの要求に応える Web サーバーを使えるようにします。
import java.net.InetSocketAddress; // 通信を受け付ける番号を指定できるようにします。
import java.net.URLDecoder; // フォームから送られた文字を元に戻す処理を使えるようにします。
import java.nio.charset.StandardCharsets; // UTF-8（日本語を扱える文字の形式）を指定できるようにします。
import java.util.ArrayList; // 項目を後から追加できる一覧を使えるようにします。
import java.util.List; // List（項目を順番に並べた一覧）を使えるようにします。
public class App { // App クラス（コードのまとまり）を定義します。
    static List<Todo> todos = new ArrayList<>(); // ★変更 Todo をためる一覧を main（起動処理）の外に置きます。
    static int nextId = 1; // ★変更 次に使う番号を1から始めます。

    public static void main(String[] args) throws Exception { // 最初に実行する処理です。途中でエラーが起きると Java に伝えます。
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0); // ポート 8080（通信の受付番号）で待ち受けるサーバーを用意します。
        todos.add(new Todo(nextId++, "牛乳を買う")); // ★変更 番号1で追加し、次の番号に進みます。
        Todo egg = new Todo(nextId++, "卵を買う"); // ★変更 番号2で作り、次の番号に進みます。
        egg.setDone(true); // ★変更 「卵を買う」を完了にします。
        todos.add(egg); // ★変更 「卵を買う」を一覧に加えます。
        server.createContext("/", exchange -> { // 「/」にアクセスされたときの処理を書きます。exchange はブラウザとの1回のやり取りです。
            String path = exchange.getRequestURI().getPath(); // ★変更 URL（ページのアドレス）から /add などのパス（行き先）を取り出します。
            String method = exchange.getRequestMethod(); // GET（ページを見る要求）か POST（入力を送る要求）かを取り出します。
            String message;
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8"); // UTF-8（文字のデータ化の方法）で書いた普通のテキストだとブラウザに伝えます。
            if (path.equals("/add") && method.equals("POST")) { // /add にフォームの入力が送られたときに処理します。
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8); // 送られてきたデータを全部読み、UTF-8 の文字にします。
                String value = body.substring(5); // 先頭の5文字「todo=」を除いて、入力部分を取り出します。
                String title = URLDecoder.decode(value, StandardCharsets.UTF_8); // ★変更 入力を元の文字に戻し、title（やることの名前）に入れます。
                if (!title.isEmpty()) { // ★変更 入力に文字があるときだけ追加します。
                    todos.add(new Todo(nextId, title)); // ★変更 今の番号と入力された名前で Todo を作って追加します。
                    nextId++; // ★変更 次に使う番号を1つ進めます。
                } // 空かどうかを調べる処理はここまでです。
                exchange.getResponseHeaders().set("Location", "/"); // ブラウザに戻り先が「/」だと伝えます。
                exchange.sendResponseHeaders(303, -1); // 303（別のページを開く指示）を返し、本文は送りません。
                exchange.close(); // このやり取りを閉じます。
                return; // 今回の処理をここで終えます。
            } else if (path.equals("/done") && method.equals("GET")) { // ★追加 「完了」のリンクが開かれたときの処理です。
                String query = exchange.getRequestURI().getQuery(); // ★追加 アドレスの「?」より後ろを受け取ります。
                if (query != null && query.startsWith("id=") && query.length() > 3) { // ★追加 「id=」の後ろに文字があるかを確認します。
                    try { // ★追加 番号への変換を試します。
                        int id = Integer.parseInt(query.substring(3)); // ★追加 「id=」の後ろを整数にします。
                        for (Todo todo : todos) { // ★追加 一覧を1件ずつ調べます。
                            if (todo.getId() == id) { // ★追加 指定された番号と一致するかを調べます。
                                todo.setDone(true); // ★追加 一致した Todo を完了にします。
                                break; // ★追加 1件見つかったので繰り返しを終えます。
                            } // ★追加 番号が一致したときの処理の終わりです。
                        } // ★追加 一覧を調べる処理の終わりです。
                    } catch (NumberFormatException e) { // ★追加 整数にできない場合は一覧をそのままにします。
                    } // ★追加 番号を使った処理の終わりです。
                } // ★追加 番号が指定されたときの処理の終わりです。
                exchange.getResponseHeaders().set("Location", "/"); // ★追加 戻り先を一覧のページに指定します。
                exchange.sendResponseHeaders(303, -1); // ★追加 303（指定したページを開く指示）を返します。
                exchange.close(); // ★追加 ブラウザとのやり取りを閉じます。
                return; // ★追加 完了の処理をここで終えます。
            } else if (path.equals("/delete") && method.equals("GET")) { // ★追加 「削除」のリンクが開かれたときの処理です。
                String query = exchange.getRequestURI().getQuery(); // ★追加 アドレスの「?」より後ろを受け取ります。
                if (query != null && query.startsWith("id=") && query.length() > 3) { // ★追加 「id=」の後ろに文字があるかを確認します。
                    try { // ★追加 番号への変換を試します。
                        int id = Integer.parseInt(query.substring(3)); // ★追加 「id=」の後ろを整数にします。
                        todos.removeIf(todo -> todo.getId() == id); // ★追加 番号が一致する Todo を一覧から取り除きます。
                    } catch (NumberFormatException e) { // ★追加 整数にできない場合は一覧をそのままにします。
                    } // ★追加 番号を使った処理の終わりです。
                } // ★追加 番号が指定されたときの処理の終わりです。
                exchange.getResponseHeaders().set("Location", "/"); // ★追加 戻り先を一覧のページに指定します。
                exchange.sendResponseHeaders(303, -1); // ★追加 303（指定したページを開く指示）を返します。
                exchange.close(); // ★追加 ブラウザとのやり取りを閉じます。
                return; // ★追加 削除の処理をここで終えます。
            } else if (path.equals("/")) { // 「/」では入力フォームと追加済み一覧を表示します。
                String html = "<!doctype html><html lang='ja'><head><meta charset='UTF-8'>"; // HTML（ページの内容を書く形式）の先頭を作ります。
                html += "<title>わたしのTodo</title>"; // ブラウザのタブに表示する名前です。
                html += "<style>body { max-width: 40rem; margin: 2rem auto; padding: 0 1rem; } h1 { font-size: 1.5rem; }</style>"; // ページの幅と余白、見出しの文字の大きさを整えます。
                html += "</head><body><h1>わたしのTodo</h1>"; // ページの先頭に見出しを表示します。
                html += "<form method='post' action='/add'><input name='todo'><button>追加</button></form>"; // 入力を /add に送るフォームを作ります。
                if (todos.isEmpty()) { // 一覧に Todo が1件もないかを調べます。
                    html += "<p>やることは、いまゼロです</p>"; // 0件のときに案内を表示します。
                } else {
                    html += "<ul>"; // フォームの後ろに箇条書きを始めます。
                    for (Todo todo : todos) { // ★変更 for 文（繰り返し処理）で Todo を1件ずつ取り出します。
                        String mark = ""; // ★変更 最初は印を空にしておきます。
                        if (todo.isDone()) { // ★変更 終わった Todo かを調べます。
                            mark = " ✔"; // ★変更 終わっていたら完了の印を入れます。
                        } // ★変更 印を決める処理の終わりです。
                        html += "<li>" + todo.getTitle() + mark + " <a href='/done?id=" + todo.getId() + "'>完了</a> <a href='/delete?id=" + todo.getId() + "'>削除</a></li>"; // ★追加 名前と印の横に、番号付きの完了・削除リンクを付けます。
                    } // 繰り返し処理の終わりです。
                    html += "</ul>"; // 箇条書きを閉じます。
                }
                html += "</body></html>"; // ページを閉じます。
                message = html; // 組み立てた一覧を返す内容にします。
                exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8"); // ブラウザに UTF-8 の HTML として表示するよう伝えます。
            } else { // ★変更 /hello や /bye など、残りの要求はここで受け付けます。
                message = "ページが見つかりません"; // ★変更 共通の返事を設定します。
            }
            byte[] body = message.getBytes("UTF-8"); // 文字を送信用のデータに変換します。
            exchange.sendResponseHeaders(200, body.length); // 200（成功を示す番号）と送るデータの長さを伝えます。
            exchange.getResponseBody().write(body); // ブラウザにデータを送ります。
            exchange.getResponseBody().close(); // データの送信を終えます。
        }); // 「/」にアクセスされたときの処理はここまでです。
        server.start(); // サーバーを起動し、ブラウザからのアクセスを待ち受けます。
        System.out.println("サーバー起動: http://localhost:8080 （止めるときは Ctrl+C）"); // 起動したことをターミナルに表示します。
    } // 最初に実行する処理の終わりです。
} // App クラスの終わりです。
