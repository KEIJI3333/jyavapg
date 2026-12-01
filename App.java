import com.sun.net.httpserver.HttpServer; // ブラウザからの要求を受けて返事をする仕組み（HttpServer）を使います。
import java.net.InetSocketAddress; // 通信の窓口となる番号（ポート）を指定するために使います。
public class App { // プログラムをまとめるクラス（コードのまとまり）です。
    public static void main(String[] args) throws Exception { // 最初に実行する処理です。問題が起きたら Java に知らせます。
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0); // 8080 番で待ち受けるサーバーを用意します。
        server.createContext("/", exchange -> { // 「/」に来た要求への返事の仕方を、ここに直接書きます。
            String path = exchange.getRequestURI().getPath(); // アクセスされたパス（アドレスの /hello などの部分）を取り出します。
            String message;
            if (path.equals("/hello")) { // パスが「/hello」と同じかを調べます。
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
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8"); // 普通の文章で、文字の表し方は UTF-8 だと伝えます。
            byte[] body = message.getBytes("UTF-8"); // 文字を UTF-8 のルールで、送信用のデータに変えます。
            exchange.sendResponseHeaders(200, body.length); // 成功を表す番号（200）と、送るデータの長さを伝えます。
            exchange.getResponseBody().write(body); // 文章のデータをブラウザへ送ります。
            exchange.getResponseBody().close(); // 文章を送り終えたことを伝えます。
        }); // 「/」に来た要求への処理はここまでです。
        server.start(); // ブラウザからの要求の待ち受けを始めます。
        System.out.println("サーバー起動: http://localhost:8080 （止めるときは Ctrl+C）"); // ターミナル（コマンドを入力する画面）に起動を知らせます。
    } // 最初に実行する処理はここまでです。
} // App クラスはここまでです。
