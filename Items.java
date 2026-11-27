public class Items { // クラス（処理をまとめる入れ物）の名前を Items にします。
    public static void main(String[] args) { // main はプログラムの実行が始まる場所です。
        String[] todos = {"牛乳を買う", "卵を買う", "パンを買う", "野菜を買う"}; // 配列（値を順番に並べたもの）を todos という名前で用意します。
        for (int i = 0; i < todos.length; i++) { // for 文（繰り返しの指示）で、i を 0 から始め、todos.length（件数）より小さい間、1 ずつ増やします。
        if (!todos[i].isEmpty()) {          // 空「ではない」なら
            System.out.println("<li>" + todos[i] + "</li>"); // todos[i]（先頭を 0 として i 番の Todo）を <li> と </li> で囲み、1 行表示します。
        } // 繰り返す処理はここまでです。
    } // 実行する処理はここまでです。
} // Items クラスはここまでです。
}
