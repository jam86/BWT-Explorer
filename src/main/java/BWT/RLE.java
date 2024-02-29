package BWT;

import java.util.ArrayList;

public class RLE {
    public static void encode(Bytes text, ArrayList<Byte> characters, ArrayList<Integer> count) {
        int runLength = 0;
        Byte currentChar = null;
        for (Byte c : text) {
            if (currentChar != null && !currentChar.equals(c)) {
                count.add(runLength);
                characters.add(currentChar);
                runLength = 0;
            }

            currentChar = c;
            runLength += 1;
        }
        if (currentChar != null) {
            count.add(runLength);
            characters.add(currentChar);
        }
    }
}
