package quandev.com.mdpsimulator.util;


import lombok.NonNull;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import tools.jackson.core.JsonPointer;
import tools.jackson.core.json.JsonReadFeature;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.*;

import java.util.List;

@UtilityClass
public class JsonUtils {

    // Tạo Mapper bất biến thông qua Builder (Thread-safe)
    private static final ObjectMapper mapper = JsonMapper.builder()
            // Tắt lỗi khi gặp thuộc tính không xác định
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            // Cấu hình cho phép ký tự điều khiển không escaped (Đã chuyển vào builder)
            .enable(JsonReadFeature.ALLOW_UNESCAPED_CONTROL_CHARS)
            .build();

    /**
     * Chuyển đổi chuỗi JSON thành JsonNode.
     * Lưu ý: Không cần 'throws JsonProcessingException' vì Jackson 3 sử dụng Unchecked Exception.
     */
    public static JsonNode toJsonNode(@NonNull String json) {
        return mapper.readTree(json);
    }

    public static ObjectNode createObjectNode() {
        return mapper.createObjectNode();
    }


    public static void setJsonVal(@NonNull JsonNode rootNode, @NonNull String keyPath, @NonNull String val) {
        setJsonVal(rootNode, keyPath, new StringNode(val));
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
        return getVal(root, keyPath).asString("");
    }

    public static Long getLongVal(@NonNull JsonNode root, @NonNull String keyPath) {
        return getVal(root, keyPath).asLong();
    }

    public static Integer getIntVal(@NonNull JsonNode root, @NonNull String keyPath) {
        return getVal(root, keyPath).asInt();
    }


    public static void setJsonValInt(@NonNull JsonNode rootNode, @NonNull String keyPath, String val) {
        setJsonVal(rootNode, keyPath, new IntNode(Integer.parseInt(val)));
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

    public static String objectToJsonException(Object object) {
        return mapper.writeValueAsString(object);
    }

    public static String objectToJson(Object object) {
        try {
            return mapper.writeValueAsString(object);
        } catch (Exception e) {
            return object.toString();
        }

    }

    public static String objectToJsonBeautiful(Object jsonObject)  {
        return mapper.writerWithDefaultPrettyPrinter().writeValueAsString(jsonObject);
    }

    public static String beautifulJsonString(String json) {
        return mapper.readTree(json).toPrettyString();
    }


    public static <T> T jsonStringToObject(String jsonString, Class<T> tClass)  {
        return mapper.readValue(jsonString, tClass);
    }

    public static <T> List<T> jsonStringArrayToList(String jsonArrayString, Class<T> elementClass) {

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

    public static <T> T jsonStringToObject(String jsonString, TypeReference<T> valueTypeRef) {
        return mapper.readValue(jsonString, valueTypeRef);
    }


}
