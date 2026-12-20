package com.drpp.plan.contract;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Applies contracts/schemaMapping.json.
 * toRpsp: BFF (UI) JSON  -> RPSP domain JSON (request direction)
 * toBff:  RPSP domain JSON -> BFF (UI) JSON  (response direction)
 */
@Component
public class SchemaMapping {

    public record Field(String bff, String rpsp, boolean required, boolean readOnly, Map<String, String> values) {}

    private final ObjectMapper json = JsonMapper.builder().build();
    private final String contractVersion;
    private final Map<String, List<Field>> models = new HashMap<>();
    private final Map<String, List<String>> operationRoles = new HashMap<>();

    public SchemaMapping() {
        this("contracts/schemaMapping.json");
    }

    SchemaMapping(String classpathLocation) {
        try (InputStream in = new ClassPathResource(classpathLocation).getInputStream()) {
            JsonNode root = json.readTree(in);
            this.contractVersion = root.get("contractVersion").asString();
            root.get("models").properties().forEach(m -> {
                List<Field> fields = new ArrayList<>();
                for (JsonNode f : m.getValue().get("fields")) {
                    Map<String, String> values = new HashMap<>();
                    if (f.has("values")) {
                        f.get("values").properties().forEach(v -> values.put(v.getKey(), v.getValue().asString()));
                    }
                    fields.add(new Field(f.get("bff").asString(), f.get("rpsp").asString(),
                            f.path("required").asBoolean(false), f.path("readOnly").asBoolean(false), values));
                }
                models.put(m.getKey(), fields);
            });
            root.get("operations").properties().forEach(op -> {
                List<String> roles = new ArrayList<>();
                op.getValue().get("roles").forEach(r -> roles.add(r.asString()));
                operationRoles.put(op.getKey(), roles);
            });
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load " + classpathLocation, e);
        }
    }

    public String contractVersion() {
        return contractVersion;
    }

    /** Roles allowed to call an operation, as listed in the contract. */
    public List<String> rolesFor(String operation) {
        return operationRoles.getOrDefault(operation, List.of());
    }

    public ObjectNode toRpsp(String model, JsonNode bffBody) {
        ObjectNode out = json.createObjectNode();
        for (Field f : fields(model)) {
            if (f.readOnly()) {
                continue;
            }
            JsonNode value = bffBody == null ? null : bffBody.get(f.bff());
            if (value == null || value.isNull()) {
                if (f.required()) {
                    throw new MappingException("Missing required field: " + f.bff());
                }
                continue;
            }
            if (!f.values().isEmpty()) {
                String mapped = f.values().get(value.asString());
                if (mapped == null) {
                    throw new MappingException("Invalid value for " + f.bff() + ": " + value.asString()
                            + ". Allowed: " + f.values().keySet());
                }
                value = json.getNodeFactory().stringNode(mapped);
            }
            setPath(out, f.rpsp(), value);
        }
        return out;
    }

    public ObjectNode toBff(String model, JsonNode rpspBody) {
        ObjectNode out = json.createObjectNode();
        for (Field f : fields(model)) {
            JsonNode value = getPath(rpspBody, f.rpsp());
            if (value == null || value.isNull() || value.isMissingNode()) {
                continue;
            }
            if (!f.values().isEmpty()) {
                String raw = value.asString();
                String uiValue = f.values().entrySet().stream()
                        .filter(e -> e.getValue().equals(raw))
                        .map(Map.Entry::getKey)
                        .findFirst()
                        .orElse(raw);
                value = json.getNodeFactory().stringNode(uiValue);
            }
            out.set(f.bff(), value);
        }
        return out;
    }

    public ArrayNode toBffList(String model, JsonNode rpspArray) {
        ArrayNode out = json.createArrayNode();
        if (rpspArray != null && rpspArray.isArray()) {
            rpspArray.forEach(item -> out.add(toBff(model, item)));
        }
        return out;
    }

    private List<Field> fields(String model) {
        List<Field> f = models.get(model);
        if (f == null) {
            throw new IllegalArgumentException("Unknown model in schemaMapping.json: " + model);
        }
        return f;
    }

    private static JsonNode getPath(JsonNode node, String dottedPath) {
        JsonNode current = node;
        for (String part : dottedPath.split("\\.")) {
            if (current == null) {
                return null;
            }
            current = current.get(part);
        }
        return current;
    }

    private static void setPath(ObjectNode root, String dottedPath, JsonNode value) {
        String[] parts = dottedPath.split("\\.");
        ObjectNode current = root;
        for (int i = 0; i < parts.length - 1; i++) {
            JsonNode next = current.get(parts[i]);
            if (!(next instanceof ObjectNode)) {
                next = current.putObject(parts[i]);
            }
            current = (ObjectNode) next;
        }
        current.set(parts[parts.length - 1], value);
    }
}
