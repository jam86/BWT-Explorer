package BWT;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

public class Fitness {
    public static int fitnessRLE(BWT.Result transform) {
        return fitnessRLE((transform.getTransformedText()));
    }

    public static int fitnessRLE(String text) {
        return fitnessRLE(new Bytes(text.getBytes(StandardCharsets.UTF_8)));
    }

    public static int fitnessRLE(Bytes text) {
        int fitness = 0;
        ArrayList<Byte> characters = new ArrayList<>();
        ArrayList<Integer> count = new ArrayList<>();
        RLE.encode(text, characters, count);
        for (int i = 0; i < characters.size(); i++) {
            ArrayList<Byte> bytes = new ArrayList<>();
            // we store as [int][char] for the RLE where both are a byte long
            // if there are more chars in a run than in a byte, more runs are used
            int len = count.get(i);
            while(len != 0) {
                if (len > 255) {
                    len -= 255;
                    bytes.add((byte)255);
                } else {
                    bytes.add((byte)len);
                    len = 0;
                }
                bytes.add(characters.get(i));
            }
            assert bytes.size() >= 2;
            fitness += bytes.size();
        }
        return fitness;
    }
}
