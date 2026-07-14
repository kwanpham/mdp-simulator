package js.technology.sgbibft2commonlibrary.util;

import lombok.experimental.UtilityClass;
import org.apache.commons.text.RandomStringGenerator;

import java.security.SecureRandom;
import java.util.concurrent.ThreadLocalRandom;

@UtilityClass
public class SystemRandomUtils {

    private static final RandomStringGenerator NUMERIC_GENERATOR =
            new RandomStringGenerator.Builder()
                    .withinRange('0', '9')
                    .get();

    public static String randomNumeric(int length) {
        return NUMERIC_GENERATOR.generate(length);
    }

    private static final char[] ALPHANUM =
            "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz".toCharArray();

    public static String randomAlphanumeric(int len) {
        char[] buf = new char[len];
        ThreadLocalRandom rnd = ThreadLocalRandom.current();

        for (int i = 0; i < len; i++) {
            buf[i] = ALPHANUM[rnd.nextInt(ALPHANUM.length)];
        }
        return new String(buf);
    }

    public static String randomAlphanumericSecure(int len) {
        char[] buf = new char[len];
        SecureRandom randomGenerator = new SecureRandom();


        for (int i = 0; i < len; i++) {
            buf[i] = ALPHANUM[randomGenerator.nextInt(ALPHANUM.length)];
        }
        return new String(buf);
    }
}
