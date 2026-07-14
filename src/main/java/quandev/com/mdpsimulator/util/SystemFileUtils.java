package js.technology.sgbibft2commonlibrary.util;

import lombok.experimental.UtilityClass;
import org.springframework.core.io.ClassPathResource;
import org.springframework.lang.NonNull;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.stream.Collectors;

@UtilityClass
public class SystemFileUtils {

    public static byte[] getBytesFromFile(@NonNull String filePath) throws IOException {
        if (filePath.startsWith("classpath")) {
            return getBytesFromResource(filePath);
        } else {
            return Files.readAllBytes(Paths.get(filePath));
        }
    }

    public static byte[] getBytesFromResource(String filePath) throws IOException {
        ClassPathResource resource = new ClassPathResource(filePath.replace("classpath:", ""));
        try (InputStream inputStream = resource.getInputStream()) {
            return inputStream.readAllBytes();
        }
    }

    public static String getResourceFileAsString(String fileName) throws IOException {
        ClassPathResource resource = new ClassPathResource(fileName.replace("classpath:", ""));
        try (InputStream inputStream = resource.getInputStream()) {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                return reader.lines().collect(Collectors.joining(System.lineSeparator()));
            }
        }
    }

}
