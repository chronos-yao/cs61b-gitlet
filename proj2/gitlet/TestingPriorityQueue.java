package gitlet;


import java.io.File;
import java.util.regex.Matcher;

public class TestingPriorityQueue {
    public static void main(String[] args) {
        /** @Stackoverflow */
        System.out.println("a/b/c/d".replaceAll("/", Matcher.quoteReplacement(File.separator)));
    }
}
