import com.sun.net.httpserver.HttpServer; // ブラウザからの要求を受けて返事をする仕組み（HttpServer）を使います。
import java.net.InetSocketAddress; // 通信の窓口となる番号（ポート）を指定するために使います。
import java.net.URLDecoder; // 入力欄から送られた文字を元に戻すために使います。
import java.nio.charset.StandardCharsets; // 文字の表し方に UTF-8 を指定するために使います。
import java.util.List; // 項目を順番に並べて扱うために使います。
import java.util.ArrayList; // 項目をあとから追加できる一覧を作るために使います。
public class App { // プログラムをまとめるクラス（コードのまとまり）です。
    public static void main(String[] args) throws Exception { // 最初に実行する処理です。問題が起きたら Java に知らせます。
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0); // 8080 番で待ち受けるサーバーを用意します。
        List<String> todos = new ArrayList<>(); // 追加した項目を覚えておく空の一覧を一度だけ作ります。
        server.createContext("/", exchange -> { // 「/」に来た要求への返事の仕方を、ここに直接書きます。
            String path = exchange.getRequestURI().getPath(); // アクセスされたパス（アドレスの /hello などの部分）を取り出します。
            String method = exchange.getRequestMethod(); // ページを開く GET か、入力を送る POST かを取り出します。
            String message;
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8"); // 普通の文章で、文字の表し方は UTF-8 だと伝えます。
            if (path.equals("/add") && method.equals("POST")) { // 「/add」に入力が送られたかを調べます。
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8); // 送られた中身を UTF-8 で読み取ります。
                String value = body.substring(5); // 先頭の「todo=」の5文字を飛ばして、入力された部分を取り出します。
                String todo = URLDecoder.decode(value, StandardCharsets.UTF_8); // 送信用に変換された文字を元に戻します。
                if (!todo.isEmpty()) { // 入力に文字があるときだけ追加します。
                    todos.add(todo); // 入力された項目を一覧に足します。
                } // 追加するかどうかの処理はここまでです。
                exchange.getResponseHeaders().set("Location", "/"); // ブラウザに次に開く場所を伝えます。
                exchange.sendResponseHeaders(303, -1); // 本文を付けず、指定した場所を開くようブラウザに伝えます。
                exchange.close(); // ブラウザへの返事を終えます。
                return; // ここでこのアクセスへの処理を終えます。
            } else if (path.equals("/")) { // トップページを開いたかを調べます。
                String html = "<form method='post' action='/add'><input name='todo'><button>追加</button></form>"; // 入力欄と追加ボタンを作ります。
                html += "<ul>"; // 入力欄の下に箇条書きの始まりを書きます。
                for (String todo : todos) { // 一覧から項目を1件ずつ取り出します。
                    html += "<li>" + todo + "</li>"; // 箇条書きに1項目を足します。
                } // すべての項目を足したら繰り返しを終えます。
                html += "</ul>"; // 箇条書きの終わりを書きます。
                message = html; // 組み立てた箇条書きを返す文章にします。
                exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8"); // ブラウザに HTML として表示し、文字を UTF-8 で読むよう伝えます。
            } else if (path.equals("/hello")) { // パスが「/hello」と同じかを調べます。
                String query = exchange.getRequestURI().getRawQuery(); // URL の「?」より後ろを取り出します。
                String name = query.substring(5); // 先頭の「name=」の5文字を飛ばして、名前を取り出します。
                message = "こんにちは、" + name + "さん！"; // あいさつと名前を「+」でつないで、返事を作ります。
            } else if (path.equals("/bye")) { // パスが「/bye」と同じかを調べます。
                message = "さようなら！";
            } else if (path.equals("/menu")) {
                message = "今日の定食はカレー";
            } else {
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
