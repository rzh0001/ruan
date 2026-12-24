package com.ruanzh.idempotent;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 防重参数摘要专用的稳定 JSON 序列化器（与全局 ObjectMapper 解耦，保证确定性）。
 *
 * <p>配置：Map key 排序（{@code ORDER_MAP_ENTRIES_BY_KEYS}）、无缩进；序列化出 JSON 树后
 * <b>递归重建</b>：对象字段按名字典序重新插入（Jackson 3 的 record 属性顺序由构造器参数顺序决定，
 * 仅靠 {@code SORT_PROPERTIES_ALPHABETICALLY} 不足以把 record 的字段归一），Map 同样按 key 字典序；
 * 数组保持原顺序。这样「字段声明顺序不同但语义相同」的 DTO（record/class）与「Map 插入顺序不同」
 * 都得到同一 JSON 串。</p>
 *
 * <p>序列化失败（循环引用、getter 抛异常、不可序列化类型等）以及空 bean（无任何可读属性的 POJO，
 * Jackson 3 默认静默输出 {@code {}}，会退化为弱摘要）一律 fail-closed；<b>空 Map</b>（如
 * {@code Map.of()}）是合法确定值 {@code {}}，<b>允许</b>，不按空 bean 拒绝。由 {@link IdempotentKeys}
 * 包装为 {@code IdempotentSerializationException}。</p>
 *
 * <p><b>嵌套空对象边界</b>：空 Map 判定依赖<b>顶层参数的运行时类型</b>（{@code Map} 允许、非 Map 拒绝）；
 * 嵌套字段的运行时类型无法从 JSON 树还原，沿用「嵌套 {@code {}} 即空 bean → fail-closed」的严格口径
 * （如 DTO 内嵌空 bean 字段仍拒绝，属于可接受的严格边界）。</p>
 *
 * @author ruanzh
 * @since 1.0
 */
final class IdempotentJson {

    /** 专用稳定 ObjectMapper：Map key 排序、无缩进；不注册全局定制（不依赖请求 DTO 字段顺序）。 */
    private static final ObjectMapper STABLE_MAPPER = JsonMapper.builder()
            .enable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
            .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
            .disable(SerializationFeature.INDENT_OUTPUT)
            .build();

    private static final JsonNodeFactory NODES = JsonNodeFactory.instance;

    private IdempotentJson() {
    }

    /**
     * 把参数列表按稳定 JSON 序列化（对象字段按名排序、Map key 排序、无空白噪声）。
     *
     * @param canonical    已跳过 Servlet 对象的参数列表（元素可为 null）
     * @param runtimeTypes 与 canonical 一一对应的运行时类型（null 表示该参数为 null）
     * @return 稳定 JSON 串
     * @throws IdempotentKeys.IdempotentSerializationException 存在无法稳定序列化的参数（空 bean、循环引用等）
     */
    static String writeCanonical(List<Object> canonical, List<Class<?>> runtimeTypes) {
        JsonNode tree = STABLE_MAPPER.valueToTree(canonical);
        assertNoEmptyBean(tree, runtimeTypes);
        JsonNode sorted = sortTree(tree);
        return STABLE_MAPPER.writeValueAsString(sorted);
    }

    /**
     * 空 bean 检测：Jackson 3 默认把「无任何可读属性的对象」序列化成 {@code {}} 而不报错，
     * 会退化成「所有空 bean 同摘要」的弱摘要（同值不同对象漏判/误判），必须 fail-closed。
     *
     * <p><b>区分空 Map 与空 bean</b>：空 Map（{@code Map.of()} 等）是合法确定值，允许（{@code {}}）；
     * 空 bean（无任何可读属性的 POJO/record）才 fail-closed。顶层参数按运行时类型判定：
     * {@code Map} 参数允许空；非 Map 的 {@code {}} 视为空 bean 拒绝。嵌套字段的运行时类型无法从
     * JSON 树还原，沿用「嵌套 {@code {}} 即空 bean」的严格口径（见类 Javadoc「已知边界」）。</p>
     *
     * <p>仅检查<b>非顶层</b>对象：顶层对象是参数容器（{@code [arg0, arg1]}），空参数列表为 {@code []}；
     * 顶层容器内出现的 {@code {}} 才代表某个参数（或嵌套字段）是不可序列化的空 bean。</p>
     */
    private static void assertNoEmptyBean(JsonNode root, List<Class<?>> runtimeTypes) {
        if (root != null && root.isArray()) {
            for (int i = 0; i < root.size(); i++) {
                Class<?> runtimeType = runtimeTypes != null && i < runtimeTypes.size()
                        ? runtimeTypes.get(i) : null;
                assertNoEmptyObject(root.get(i), runtimeType);
            }
        }
    }

    private static void assertNoEmptyObject(JsonNode node, Class<?> runtimeType) {
        if (node == null || node.isNull() || node.isValueNode()) {
            return;
        }
        if (node.isArray()) {
            for (JsonNode element : node) {
                assertNoEmptyObject(element, null);
            }
            return;
        }
        if (node.isObject() && node.isEmpty()) {
            // 空 Map（Map.of() 等）是合法确定值 {}，允许；非 Map 的空对象视为空 bean，fail-closed
            if (runtimeType != null && Map.class.isAssignableFrom(runtimeType)) {
                return;
            }
            throw new IdempotentKeys.IdempotentSerializationException(
                    "参数存在空对象（无可读属性），无法稳定序列化（fail-closed）");
        }
        for (Map.Entry<String, JsonNode> property : node.properties()) {
            assertNoEmptyObject(property.getValue(), null);
        }
    }

    /** 递归按字段名/Map key 字典序重建 JSON 树（数组保持元素顺序）。 */
    private static JsonNode sortTree(JsonNode node) {
        if (node == null || node.isNull() || node.isValueNode()) {
            return node;
        }
        if (node.isArray()) {
            ArrayNode sortedArray = NODES.arrayNode(node.size());
            for (JsonNode element : node) {
                sortedArray.add(sortTree(element));
            }
            return sortedArray;
        }
        // 对象（POJO/record/Map 序列化结果统一为 ObjectNode）：字段名按字典序重新插入
        Map<String, JsonNode> ordered = new TreeMap<>();
        for (Map.Entry<String, JsonNode> property : node.properties()) {
            ordered.put(property.getKey(), sortTree(property.getValue()));
        }
        ObjectNode sortedObject = NODES.objectNode();
        for (Map.Entry<String, JsonNode> property : ordered.entrySet()) {
            sortedObject.set(property.getKey(), property.getValue());
        }
        return sortedObject;
    }
}
