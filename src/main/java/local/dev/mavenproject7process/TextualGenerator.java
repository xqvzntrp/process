package local.dev.mavenproject7process;

import java.util.HashMap;
import java.util.List;
import local.dev.mavenproject7process.ProcessModel.*;

/** Deterministic LF printout, based solely on the conceptual model. */
public final class TextualGenerator {
    public String generate(ProcessModel model) {
        return print(model.process(), label(model.process()));
    }

    private static String label(BaseElement element) {
        return element.name().isBlank() ? "[" + element.id() + "]"
                : element.name() + " [" + element.id() + "]";
    }

    private static String typeName(FlowNode node) {
        if (node instanceof SubProcess) return "Subprocess";
        if (node instanceof Event event) return event.type() == EventType.START ? "Start Event" : "End Event";
        if (node instanceof Gateway gateway)
            return gateway.type() == GatewayType.PARALLEL ? "Parallel Gateway" : "Exclusive Gateway";
        return "Task";
    }

    // Wrap element-level questions at 48 characters, keeping continuations aligned.
    private static String wrapQuestion(String text) {
        var result = new StringBuilder();
        int length = 0;
        for (String word : text.split(" ")) {
            if (length > 0 && length + 1 + word.length() > 48) {
                result.append("\n        ");
                length = 0;
            }
            if (length > 0) {
                result.append(' ');
                length++;
            }
            result.append(word);
            length += word.length();
        }
        return result.toString();
    }

    private static void documentation(StringBuilder out, List<String> blocks, String indent) {
        for (int i = 0; i < blocks.size(); i++) {
            if (i > 0) out.append('\n');
            String block = blocks.get(i);
            if (block.isEmpty()) continue;
            for (String line : block.split("\n", -1)) {
                if (!line.isBlank()) out.append(indent).append(line);
                out.append('\n');
            }
        }
    }

    private static void details(StringBuilder out, BaseElement element) {
        if (!element.documentation().isEmpty()) {
            out.append("    Documentation:\n");
            documentation(out, element.documentation(), "      ");
        }
        if (element instanceof SequenceFlow flow) flow.condition().ifPresent(condition ->
                out.append("    Condition:\n      ").append(condition).append('\n'));
        if (!element.openQuestions().isEmpty()) {
            out.append("    Open Questions:\n");
            for (var question : element.openQuestions())
                out.append("      - ").append(wrapQuestion(question)).append('\n');
        }
    }

    private static String print(FlowElementsContainer scope, String path) {
        var base = (BaseElement) scope;
        var nodes = scope.flowNodes();
        var lanes = scope.lanes();
        var assignments = new HashMap<FlowNode, Lane>();
        for (var lane : lanes) for (var node : lane.flowNodeRefs()) assignments.put(node, lane);

        var out = new StringBuilder(scope instanceof ProcessModel.Process ? "PROCESS: " : "SUBPROCESS: ")
                .append(base.name().isBlank() ? "[" + base.id() + "]" : base.name())
                .append("\nID: ").append(base.id()).append("\nPATH: ").append(path).append('\n');
        if (!base.documentation().isEmpty()) {
            out.append("\nDOCUMENTATION\n\n");
            documentation(out, base.documentation(), "  ");
        }
        if (!base.openQuestions().isEmpty()) {
            out.append("\nOPEN QUESTIONS\n\n");
            for (var question : base.openQuestions()) out.append("  - ").append(question).append('\n');
        }
        if (!lanes.isEmpty()) {
            out.append("\nLANES\n\n");
            for (var lane : lanes) out.append("  ").append(label(lane)).append('\n');
        }
        if (!nodes.isEmpty()) {
            out.append("\nFLOW NODES\n");
            for (var node : nodes) {
                out.append("\n  [").append(node.id()).append("]\n    Type: ").append(typeName(node)).append('\n');
                if (!node.name().isBlank()) out.append("    Name: ").append(node.name()).append('\n');
                if (assignments.containsKey(node))
                    out.append("    Lane: ").append(label(assignments.get(node))).append('\n');
                if (node instanceof Gateway gateway) {
                    var direction = gateway.direction();
                    out.append("    Direction: ").append(direction.xmlName).append("\n    Semantics:\n      ")
                            .append(gateway.type() == GatewayType.PARALLEL
                                    ? direction.parallelSemantics : direction.exclusiveSemantics).append('\n');
                }
                if (node instanceof SubProcess sub)
                    out.append("    Internal Process: ").append(sub.isDefined() ? "Defined" : "Undefined").append('\n');
                details(out, node);
            }
        }
        if (!scope.sequenceFlows().isEmpty()) {
            out.append("\nSEQUENCE FLOWS\n");
            for (var flow : scope.sequenceFlows()) {
                out.append("\n  [").append(flow.id()).append("]\n    ").append(label(flow.source()))
                        .append("\n      ").append(flow.name().isBlank() ? "->" : "--[" + flow.name() + "]-->")
                        .append(' ').append(label(flow.target())).append('\n');
                details(out, flow);
            }
        }
        if (scope instanceof SubProcess sub && !sub.isDefined())
            out.append("\nINTERNAL PROCESS\n\n  Undefined.\n");
        for (var node : nodes) if (node instanceof SubProcess sub)
            out.append("\n\n==================================================\n\n")
                    .append(print(sub, path + "\n      > " + label(sub)));
        return out.toString();
    }
}
