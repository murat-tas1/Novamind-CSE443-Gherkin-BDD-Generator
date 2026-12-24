package edu.cse443.gherkingen.persistence;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import edu.cse443.gherkingen.domain.ActionNode;
import edu.cse443.gherkingen.domain.ActorNode;
import edu.cse443.gherkingen.domain.ConditionKind;
import edu.cse443.gherkingen.domain.ConditionNode;
import edu.cse443.gherkingen.domain.ExpectedBehaviorNode;
import edu.cse443.gherkingen.domain.GenerationOptions;
import edu.cse443.gherkingen.domain.OutcomeNode;
import edu.cse443.gherkingen.domain.RequirementNode;
import edu.cse443.gherkingen.domain.ScenarioType;
import edu.cse443.gherkingen.domain.SyntaxNode;
import edu.cse443.gherkingen.domain.SyntaxNodeVisitor;
import edu.cse443.gherkingen.domain.TextSpan;
import edu.cse443.gherkingen.domain.TriggerNode;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Converts syntax trees and options to JSON and back. */
public final class RecordMapper {

    /** Returns the tree as JSON. */
    public String treeToJson(RequirementNode root) {
        return toJson(root).toString();
    }

    /** Returns the tree stored in {@code json}. */
    public RequirementNode treeFromJson(String json) {
        return (RequirementNode) fromJson(JsonParser.parseString(json).getAsJsonObject());
    }

    /** Returns the enabled flows as a JSON array. */
    public String optionsToJson(GenerationOptions options) {
        JsonArray array = new JsonArray();
        for (ScenarioType type : ScenarioType.values()) {
            if (options.isEnabled(type)) {
                array.add(type.name());
            }
        }
        return array.toString();
    }

    /** Returns the options stored in {@code json}. */
    public GenerationOptions optionsFromJson(String json) {
        Set<ScenarioType> flows = EnumSet.noneOf(ScenarioType.class);
        for (JsonElement element : JsonParser.parseString(json).getAsJsonArray()) {
            flows.add(ScenarioType.valueOf(element.getAsString()));
        }
        return new GenerationOptions(flows);
    }

    private static JsonObject toJson(SyntaxNode node) {
        JsonWriter writer = new JsonWriter(node);
        node.accept(writer);
        return writer.json;
    }

    private SyntaxNode fromJson(JsonObject json) {
        String id = text(json, "id");
        TextSpan span = new TextSpan(json.get("start").getAsInt(), json.get("end").getAsInt());
        String type = text(json, "type");
        switch (type) {
            case "RequirementNode":
                List<SyntaxNode> children = new ArrayList<>();
                json.getAsJsonArray("children").forEach(c -> children.add(fromJson(c.getAsJsonObject())));
                return new RequirementNode(id, span, text(json, "title"), children);
            case "ActorNode":
                return new ActorNode(id, span, text(json, "name"), json.get("system").getAsBoolean());
            case "ActionNode":
                return new ActionNode(id, span, text(json, "verb"), text(json, "object"));
            case "ConditionNode":
                return new ConditionNode(id, span, text(json, "expression"), ConditionKind.valueOf(text(json, "kind")));
            case "TriggerNode":
                return new TriggerNode(id, span, text(json, "event"));
            case "ExpectedBehaviorNode":
                return new ExpectedBehaviorNode(id, span, text(json, "response"));
            case "OutcomeNode":
                return new OutcomeNode(id, span, text(json, "description"));
            default:
                throw new IllegalArgumentException("Unknown node type " + type);
        }
    }

    private static String text(JsonObject json, String key) {
        return json.get(key).getAsString();
    }

    /** Visitor that writes one node. */
    private static final class JsonWriter implements SyntaxNodeVisitor {
        private final JsonObject json = new JsonObject();

        private JsonWriter(SyntaxNode node) {
            json.addProperty("type", node.typeName());
            json.addProperty("id", node.getNodeId());
            json.addProperty("start", node.getSpan().start());
            json.addProperty("end", node.getSpan().end());
        }

        @Override
        public void visit(RequirementNode node) {
            json.addProperty("title", node.getTitle());
            JsonArray children = new JsonArray();
            node.children().forEach(c -> children.add(toJson(c)));
            json.add("children", children);
        }

        @Override
        public void visit(ActorNode node) {
            json.addProperty("name", node.getName());
            json.addProperty("system", node.isSystem());
        }

        @Override
        public void visit(ActionNode node) {
            json.addProperty("verb", node.getVerb());
            json.addProperty("object", node.getObject());
        }

        @Override
        public void visit(ConditionNode node) {
            json.addProperty("expression", node.getExpression());
            json.addProperty("kind", node.getKind().name());
        }

        @Override
        public void visit(TriggerNode node) {
            json.addProperty("event", node.getEvent());
        }

        @Override
        public void visit(ExpectedBehaviorNode node) {
            json.addProperty("response", node.getResponse());
        }

        @Override
        public void visit(OutcomeNode node) {
            json.addProperty("description", node.getDescription());
        }
    }
}
