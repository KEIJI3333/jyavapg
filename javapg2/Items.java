package javapg2; // このプログラムが javapg2 というグループに属することを示します。
public class Items { // Items というクラス（コードのまとまり）を定義します。
    public static void main(String[] args) { // main はプログラムが最初に実行する処理です。
        String[] todos = {"牛乳を買う", "卵を買う", "パンを買う"}; // 配列（値を順番に並べたもの）に文字列（文字の並び）を入れます。
        for (int i = 0; i < todos.length; i++) { // for 文（繰り返し処理）で、i を 0 から始め、todos.length（配列の件数）より小さい間、1 ずつ増やします。
            System.out.println("<li>" + todos[i] + "</li>"); // todos[i] で位置 i の Todo を取り出し、前後に <li> と </li> を付けて1行表示します。
        } // 繰り返し処理の終わりです。
    } // main の終わりです。
} // Items クラスの終わりです。
