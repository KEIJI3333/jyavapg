package javapg2; // このコードが javapg2 というグループに属することを示します。
import java.util.ArrayList; // 項目を後から追加できる一覧を使えるようにします。
import java.util.List; // List（項目を順番に並べた一覧）を使えるようにします。
public class Main { // Main クラス（実行する処理をまとめたもの）を定義します。
    public static void main(String[] args) { // main はプログラムを実行すると最初に呼ばれる処理です。
        List<Todo> todos = new ArrayList<>(); // Todo だけを入れられる空の一覧を作ります。
        todos.add(new Todo("牛乳を買う", false)); // まだ済んでいない（false）Todo を追加します。
        todos.add(new Todo("ゴミを出す", true)); // 済んだ（true）Todo を追加します。
        for (Todo todo : todos) { // for 文（繰り返し処理）で一覧の先頭から Todo を1件ずつ取り出します。
            System.out.println(todo.toItem()); // toItem() で作った文字列（文字の並び）を1行表示します。
        } // 繰り返し処理の終わりです。
    } // main の終わりです。
} // Main クラスの終わりです。
class Todo { // Todo クラス（やること1件分の情報と処理をまとめたもの）を定義します。
    private final int id; // App の一覧で使う番号です。
    private final String title; // タイトルを文字列（文字の並び）として保存します。
    private boolean done; // 済んだかどうかを true（済んだ）か false（まだ）で保存します。
    Todo(String title, boolean done) { // Todo を作るときにタイトルと済んだかどうかを受け取ります。
        this(0, title); // Main の表示処理では番号を使わないため、0 を入れます。
        this.done = done; // 受け取った済んだかどうかを、この Todo に保存します。
    } // Main が使う初期設定の終わりです。
    Todo(int id, String title) { // App では番号とタイトルを受け取ります。
        this.id = id; // 受け取った番号を、この Todo に保存します。
        this.title = title; // 受け取ったタイトルを、この Todo に保存します。
        this.done = false; // 新しく追加した Todo は未完了から始めます。
    } // App が使う初期設定の終わりです。
    int getId() { // Todo の番号を返します。
        return id;
    }
    String getTitle() { // Todo のタイトルを返します。
        return title;
    }
    boolean isDone() { // Todo が済んだかどうかを返します。
        return done;
    }
    void setDone(boolean done) { // Todo が済んだかどうかを書き換えます。
        this.done = done;
    }
    String toItem() { // toItem メソッド（表示する文字列を作る処理）を定義します。
        if (done) { // 済んでいる場合にだけ、次の行を実行します。
            return "<li>[済] " + title + "</li>"; // タイトルの前に「[済] 」を付けて返します。
        } // 済んでいる場合の処理の終わりです。
        return "<li>" + title + "</li>"; // まだ済んでいない場合はタイトルだけを <li> と </li> で囲んで返します。
    } // toItem の終わりです。
} // Todo クラスの終わりです。
