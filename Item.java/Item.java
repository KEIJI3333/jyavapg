public class Item { // Item という名前でプログラムをまとめます。
    public static void main(String[] args) { // ここからプログラムが動き始めます。
        String title = "踊る"; // 文字を入れる箱（変数）title に「牛乳を買う」を入れます。
        String html = "<li>" + title + "</li>"; // + で文字をつなぎ、ウェブページの箇条書き1項目を表す文字列を作ります。
        System.out.println(html); // 作った文字列をターミナル（文字で操作する画面）に1行表示します。
        boolean done = false;
        System.out.println(done);
        int count = 3;
        System.out.println("いま" + count + "件");
    } // プログラムが実行する手順はここまでです。
} // Item のまとまりはここまでです。
