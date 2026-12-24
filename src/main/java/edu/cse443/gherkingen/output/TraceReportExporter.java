package edu.cse443.gherkingen.output;

import edu.cse443.gherkingen.domain.GherkinFeature;
import edu.cse443.gherkingen.domain.GherkinScenario;
import edu.cse443.gherkingen.domain.GherkinStep;
import edu.cse443.gherkingen.domain.TraceLink;
import java.io.IOException;
import java.nio.file.Path;

/** Writes the links between steps and requirement elements as CSV (FR-42). */
public final class TraceReportExporter {

    /** Writes one line per trace link and returns the file. */
    public Path exportCsv(GherkinFeature feature, Path target) throws IOException {
        StringBuilder sb = new StringBuilder("Requirement,Scenario,Scenario type,Step,Keyword,Text,Node,Node type,"
                + "Span start,Span end\n");
        for (GherkinScenario scenario : feature.scenarios()) {
            for (GherkinStep step : scenario.steps()) {
                for (TraceLink link : step.traceLinks()) {
                    row(sb, feature.sourceRequirementId(), scenario.title(), scenario.type().displayName(),
                            String.valueOf(step.position()), step.keyword().text(), step.text(), link.nodeId(),
                            link.nodeType(), String.valueOf(link.span().start()), String.valueOf(link.span().end()));
                }
            }
        }
        AtomicFileWriter.write(target, sb.toString());
        return target;
    }

    private void row(StringBuilder sb, String... cells) {
        for (int i = 0; i < cells.length; i++) {
            String cell = cells[i];
            boolean quote = cell.matches("(?s).*[,\"\\r\\n].*");
            sb.append(i == 0 ? "" : ",").append(quote ? "\"" + cell.replace("\"", "\"\"") + "\"" : cell);
        }
        sb.append('\n');
    }
}
