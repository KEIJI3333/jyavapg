package javapg2;
public class Item { // Item という名前で、クラス（プログラムをまとめる枠）を作ります。
    public static void main(String[] args) { // main は、プログラムが最初に実行する場所です。
        String title = "牛乳を買う"; // String 型（文字の並びを扱う種類）の変数（値に付ける名前）title に、文字を入れます。
        String html = "<li>" + title + "</li>"; // + で文字をつなぎ、HTML（ウェブページを書くための形式）のリスト項目を1つ作ります。
        System.out.println(html); // ターミナル（コマンドを入力する画面）に、作った文字の並びを1行表示します。
    } // main の終わりです。
} // Item クラスの終わりです。

