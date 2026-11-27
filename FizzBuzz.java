public class FizzBuzz {
    // main メソッドは、プログラムの実行が始まる場所です。
    public static void main(String[] args) {
        // for 文で、i を 1 から 100 まで 1 ずつ増やして繰り返します。
        for (int i = 1; i <= 100; i++) {
            // % は割り算の余りを求めます。両方の余りが 0 の場合を最初に調べます。
            if (i % 3 == 0 && i % 5 == 0) {
                System.out.println("FizzBuzz");
            // ここまでの条件に当てはまらず、3 で割り切れる場合です。
            } else if (i % 3 == 0) {
                System.out.println("Fizz");
            // ここまでの条件に当てはまらず、5 で割り切れる場合です。
            } else if (i % 5 == 0) {
                System.out.println("Buzz");
            } else {
                // どの条件にも当てはまらない場合は、数字をそのまま表示します。
                System.out.println(i);
            }
        }
    }
}
