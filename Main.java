import java.util.ArrayList; // 項目を後から追加できる一覧（ArrayList）を使えるようにします。
import java.util.List; // 項目を順番に並べる一覧（List）を使えるようにします。
public class Main { // プログラムの入口をまとめるクラス（ひとまとまりのコード）です。
    public static void main(String[] args) { // main メソッド（実行時に最初に呼ばれる処理）です。
        List<Todo> todos = new ArrayList<>(); // Todo だけを入れる空の一覧を作ります。
        todos.add(new Todo("牛乳を買う", false)); // まだ済んでいない用事を一覧に追加します。
        todos.add(new Todo("ゴミを出す", true)); // 済んだ用事を一覧に追加します。
        for (Todo todo : todos) { // for（繰り返し）で、一覧から用事を順番に1件ずつ取り出します。
            System.out.println(todo.toItem()); // 用事を1行の文字列（文字の並び）に変えて画面に表示します。
        } // 繰り返しの終わりです。
    } // main メソッドの終わりです。
} // Main クラスの終わりです。
class Todo { // 用事1件分の情報と処理をまとめるクラスです。
    private final String title; // 用事のタイトルを文字列（String）として覚えておきます。
    private final boolean done; // 済んだかどうかを true か false のどちらか（boolean）で覚えておきます。
    Todo(String title, boolean done) { // コンストラクター（用事を作るときの初期設定）です。
        this.title = title; // 受け取ったタイトルを、この用事の情報として保存します。
        this.done = done; // 受け取った「済んだかどうか」を、この用事の情報として保存します。
    } // コンストラクターの終わりです。
    String toItem() { // 用事を <li> と </li> で囲んだ1行の文字列にするメソッド（処理のまとまり）です。
        if (done) { // if（もし〜なら）で、この用事が済んだかを確かめます。
            return "<li>[済] " + title + "</li>"; // 済んでいれば、タイトルに「[済] 」を付けて返します。
        } // 済んでいる場合の処理はここまでです。
        return "<li>" + title + "</li>"; // まだ済んでいなければ、タイトルだけを囲んで返します。
    } // toItem メソッドの終わりです。
} // Todo クラスの終わりです。
