package edu.cse443.gherkingen.ui;

import edu.cse443.gherkingen.domain.GenerationOptions;
import edu.cse443.gherkingen.domain.ScenarioType;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import javafx.scene.control.CheckBox;
import javafx.scene.layout.FlowPane;

/** One check box for each alternative-flow type (FR-51). */
final class FlowCheckBoxes extends FlowPane {

    private final Map<ScenarioType, CheckBox> boxes = new EnumMap<>(ScenarioType.class);

    FlowCheckBoxes(String idPrefix, Runnable onChange) {
        super(14, 6);
        for (ScenarioType type : ScenarioType.values()) {
            if (type != ScenarioType.NORMAL) {
                CheckBox box = new CheckBox(type.displayName());
                box.setId(idPrefix + type.name());
                box.setOnAction(e -> onChange.run());
                boxes.put(type, box);
                getChildren().add(box);
            }
        }
    }

    GenerationOptions getOptions() {
        Set<ScenarioType> flows = EnumSet.noneOf(ScenarioType.class);
        boxes.forEach((type, box) -> {
            if (box.isSelected()) {
                flows.add(type);
            }
        });
        return new GenerationOptions(flows);
    }

    void setOptions(GenerationOptions options) {
        boxes.forEach((type, box) -> box.setSelected(options.isEnabled(type)));
    }
}
