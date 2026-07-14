package js.technology.sgbibft2commonlibrary.util;


import com.fasterxml.jackson.core.JsonPointer;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.json.JsonReadFeature;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.*;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.NonNull;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;

import java.util.List;

@UtilityClass
public class JsonUtils {

    private static final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    public static JsonNode toJsonNode(@NonNull String json) throws JsonProcessingException {
        mapper.configure(
                JsonReadFeature.ALLOW_UNESCAPED_CONTROL_CHARS.mappedFeature(),
                true
        );
        return mapper.readTree(json);
    }

    public static ObjectNode createObjectNode() {
        return mapper.createObjectNode();
    }


    public static void setJsonVal(@NonNull JsonNode rootNode, @NonNull String keyPath, @NonNull String val) {
        setJsonVal(rootNode, keyPath, new TextNode(val));
    }

    public static void setJsonVal(@NonNull JsonNode rootNode, @NonNull String keyPath, @NonNull Integer val) {
        setJsonVal(rootNode, keyPath, new IntNode(val));
    }

    public static void setJsonVal(@NonNull JsonNode rootNode, @NonNull String keyPath, @NonNull Long val) {
        setJsonVal(rootNode, keyPath, new LongNode(val));
    }

    public static void setJsonVal(@NonNull JsonNode rootNode, @NonNull String keyPath, boolean val) {
        setJsonVal(rootNode, keyPath, val ? BooleanNode.TRUE : BooleanNode.FALSE);
    }

    public static void setJsonVal(@NonNull JsonNode rootNode, @NonNull String keyPath, Double val) {
        setJsonVal(rootNode, keyPath, DoubleNode.valueOf(val));
    }

    public static void setJsonVal(@NonNull JsonNode rootNode, @NonNull String keyPath, @NonNull JsonNode val) {

        JsonPointer pointer = JsonPointer.compile(keyPath);
        JsonPointer parentPointer = pointer.head();
        JsonNode parentNode = rootNode.at(parentPointer);
        String fieldName = pointer.last().toString().substring(1);


        if (parentNode.isMissingNode() || parentNode.isNull()) {
            parentNode = StringUtils.isNumeric(fieldName) ? mapper.createArrayNode() : mapper.createObjectNode();
            setJsonVal(rootNode, parentPointer.toString(), parentNode); // recursively reconstruct hierarchy
        }

        if (parentNode.isArray()) {
            ArrayNode arrayNode = (ArrayNode) parentNode;
            int index = Integer.parseInt(fieldName);
            // expand array in case index is greater than array size (like JavaScript does)
            for (int i = arrayNode.size(); i <= index; i++) {
                arrayNode.addNull();
            }
            arrayNode.set(index, val);
        } else if (parentNode.isObject()) {
            ((ObjectNode) parentNode).set(fieldName, val);
        } else {
            throw new IllegalArgumentException("`" + fieldName + "` can't be set for parent node `"
                    + parentPointer + "` because parent is not a container but " + parentNode.getNodeType().name());
        }
    }


    public static JsonNode getVal(@NonNull JsonNode root, @NonNull String keyPath) {
        return root.at(keyPath);
    }


    public static String getStringVal(@NonNull JsonNode root, @NonNull String keyPath) {
        return getVal(root, keyPath).asText("");
    }

    public static Long getLongVal(@NonNull JsonNode root, @NonNull String keyPath) {
        return getVal(root, keyPath).asLong();
    }

    public static Integer getIntVal(@NonNull JsonNode root, @NonNull String keyPath) {
        return getVal(root, keyPath).asInt();
    }


    public static void setJsonValInt(@NonNull JsonNode rootNode, @NonNull String keyPath, String val) {
        setJsonVal(rootNode , keyPath , new IntNode(Integer.parseInt(val)));
    }


    public static String getStringValRequired(@NonNull JsonNode root, @NonNull String keyPath) {
        String value = getVal(root, keyPath).asText("");
        if (StringUtils.isBlank(value))
            throw new RuntimeException("Blank field " + keyPath);

        return value;
    }

    public static void remove(@NonNull JsonNode root, @NonNull String keyPath) {


        String key = keyPath.substring(keyPath.lastIndexOf("/") + 1);
        String parentPath = keyPath.substring(0, keyPath.lastIndexOf("/"));

        if (key.isEmpty() || parentPath.isEmpty())
            return;

        JsonNode parentNode = root.at(parentPath);
        if (parentNode == null || parentNode.isMissingNode())
            return;

        JsonNode keyNode = parentNode.path(key);
        if (keyNode == null || keyNode.isMissingNode())
            return;

        ObjectNode objNode = (ObjectNode) parentNode;
        objNode.remove(key);
    }

    public static void removeKey(@NonNull JsonNode root, @NonNull String keyPath) {
        if (keyPath.isEmpty())
            return;

        String key = keyPath.substring(keyPath.lastIndexOf("/") + 1);
        String parentPath = keyPath.substring(0, keyPath.lastIndexOf("/"));

        if (key.isEmpty())
            return;

        JsonNode parentNode = root.at(parentPath);
        if (parentNode == null || parentNode.isMissingNode())
            return;

        JsonNode keyNode = parentNode.path(key);
        if (keyNode == null || keyNode.isMissingNode())
            return;

        ObjectNode objNode = (ObjectNode) parentNode;
        objNode.remove(key);
    }

    public static String objectToJsonException(Object object) throws JsonProcessingException {
        return mapper.writeValueAsString(object);
    }

    public static String objectToJson(Object object) {
        try {
            return mapper.writeValueAsString(object);
        } catch (Exception e) {
            return object.toString();
        }

    }

    public static String objectToJsonBeautiful(Object jsonObject) throws JsonProcessingException {
        return mapper.writerWithDefaultPrettyPrinter().writeValueAsString(jsonObject);
    }

    public static String beautifulJsonString(String json) throws JsonProcessingException {
        return mapper.readTree(json).toPrettyString();
    }


    public static <T> T jsonStringToObject(String jsonString, Class<T> tClass) throws JsonProcessingException {
        return mapper.readValue(jsonString, tClass);
    }

    public static <T> List<T> jsonStringArrayToList(String jsonArrayString, Class<T> elementClass)
            throws JsonProcessingException {

        if (jsonArrayString == null || jsonArrayString.trim().isEmpty()) {
            return List.of(); // hoặc Collections.emptyList()
        }


        // Cách 1: Dùng TypeFactory (khuyến nghị - sạch sẽ, type-safe)
        JavaType listType = mapper.getTypeFactory()
                .constructCollectionType(List.class, elementClass);

        return mapper.readValue(jsonArrayString, listType);

        // Cách 2: Dùng TypeReference (cũng ok, nhưng cần anonymous class)
        // return objectMapper.readValue(jsonArrayString, new TypeReference<List<T>>() {});
        // → Cách này chỉ hoạt động nếu gọi trực tiếp với kiểu cụ thể, không nên dùng trong generic method
    }

    public static <T> T jsonStringToObject(String jsonString, TypeReference<T> valueTypeRef) throws JsonProcessingException {
        return mapper.readValue(jsonString, valueTypeRef);
    }


    public static String unescape(String input) {
        StringBuilder builder = new StringBuilder();

        int i = 0;
        while (i < input.length()) {
            char delimiter = input.charAt(i);
            i++; // consume letter or backslash

            if (delimiter == '\\' && i < input.length()) {

                // consume first after backslash
                char ch = input.charAt(i);
                i++;

                if (ch == '\\' || ch == '/' || ch == '"' || ch == '\'') {
                    builder.append(ch);
                } else if (ch == 'n')
                    builder.append('\n');
                else if (ch == 'r')
                    builder.append('\r');
                else if (ch == 't')
                    builder.append('\t');
                else if (ch == 'b')
                    builder.append('\b');
                else if (ch == 'f')
                    builder.append('\f');
                else if (ch == 'u') {

                    StringBuilder hex = new StringBuilder();
                    // expect 4 digits
                    if (i + 4 > input.length()) {
                        throw new RuntimeException("Not enough unicode digits! ");
                    }
                    for (char x : input.substring(i, i + 4).toCharArray()) {
                        if (!Character.isLetterOrDigit(x)) {
                            throw new RuntimeException("Bad character in unicode escape.");
                        }
                        hex.append(Character.toLowerCase(x));
                    }
                    i += 4; // consume those four digits.

                    int code = Integer.parseInt(hex.toString(), 16);
                    builder.append((char) code);
                } else {
                    throw new RuntimeException("Illegal escape sequence: \\" + ch);
                }
            } else { // it's not a backslash, or it's the last character.
                builder.append(delimiter);
            }
        }
        return builder.toString();
    }

}
