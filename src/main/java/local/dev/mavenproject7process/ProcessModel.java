package local.dev.mavenproject7process;

import java.util.*;

/** Immutable, descriptive process knowledge. No serialization or presentation dependencies. */
public final class ProcessModel {
    private final String definitionsId;
    private final String targetNamespace;
    private final Process process;
    private final Map<String, BaseElement> elements;

    public ProcessModel(String definitionsId, String targetNamespace, Process process) {
        this.definitionsId = Objects.requireNonNull(definitionsId);
        this.targetNamespace = Objects.requireNonNull(targetNamespace);
        require(!targetNamespace.isBlank(), "Missing targetNamespace");
        this.process = Objects.requireNonNull(process);
        var ids = new HashSet<String>();
        if (!definitionsId.isEmpty()) addId(ids, definitionsId);
        var index = new LinkedHashMap<String, BaseElement>();
        collect(process, ids, index);
        this.elements = Collections.unmodifiableMap(index);
    }

    public String definitionsId() { return definitionsId; }
    public String targetNamespace() { return targetNamespace; }
    public Process process() { return process; }
    /** Global lookup, including lane sets; definitions metadata is held by this model. */
    public Optional<BaseElement> element(String id) { return Optional.ofNullable(elements.get(id)); }

    public abstract static sealed class BaseElement permits Process, LaneSet, Lane, FlowElement {
        private final String id;
        private final String name;
        private final List<String> documentation;
        private final List<String> openQuestions;

        private BaseElement(String id, String name, List<String> documentation, List<String> openQuestions) {
            require(Objects.requireNonNull(id).matches("[A-Za-z_][A-Za-z0-9._-]*"), "Invalid ID: " + id);
            this.id = id;
            this.name = Objects.requireNonNull(name);
            this.documentation = List.copyOf(documentation);
            this.openQuestions = List.copyOf(openQuestions);
        }
        public final String id() { return id; }
        public final String name() { return name; }
        /** Ordered blocks; line breaks, relative indentation and interior spacing are retained. */
        public final List<String> documentation() { return documentation; }
        /** Descriptive uncertainty; never interpreted as executable logic. */
        public final List<String> openQuestions() { return openQuestions; }
    }

    public sealed interface FlowElementsContainer permits Process, SubProcess {
        List<FlowElement> flowElements();
        List<LaneSet> laneSets();
        default List<FlowNode> flowNodes() {
            return flowElements().stream().filter(FlowNode.class::isInstance).map(FlowNode.class::cast).toList();
        }
        default List<SequenceFlow> sequenceFlows() {
            return flowElements().stream().filter(SequenceFlow.class::isInstance).map(SequenceFlow.class::cast).toList();
        }
        default List<Lane> lanes() { return laneSets().stream().flatMap(s -> s.lanes().stream()).toList(); }
    }

    /** A root process is a container, never a sequence-flow endpoint. */
    public static final class Process extends BaseElement implements FlowElementsContainer {
        private final List<FlowElement> flowElements;
        private final List<LaneSet> laneSets;
        public Process(String id, String name, List<String> documentation, List<String> openQuestions,
                       List<FlowElement> flowElements, List<LaneSet> laneSets) {
            super(id, name, documentation, openQuestions);
            this.flowElements = List.copyOf(flowElements);
            this.laneSets = List.copyOf(laneSets);
            validateScope(this);
        }
        public List<FlowElement> flowElements() { return flowElements; }
        public List<LaneSet> laneSets() { return laneSets; }
    }

    /** Retains grouping and IDs without making lane sets part of the flow graph. */
    public static final class LaneSet extends BaseElement {
        private final List<Lane> lanes;
        public LaneSet(String id, List<Lane> lanes) {
            super(id, "", List.of(), List.of());
            this.lanes = List.copyOf(lanes);
        }
        public List<Lane> lanes() { return lanes; }
    }

    public static final class Lane extends BaseElement {
        private final List<FlowNode> flowNodeRefs;
        public Lane(String id, String name, List<FlowNode> flowNodeRefs) {
            super(id, name, List.of(), List.of());
            this.flowNodeRefs = List.copyOf(flowNodeRefs);
        }
        public List<FlowNode> flowNodeRefs() { return flowNodeRefs; }
    }

    public abstract static sealed class FlowElement extends BaseElement permits SequenceFlow, FlowNode {
        private FlowElement(String id, String name, List<String> docs, List<String> questions) {
            super(id, name, docs, questions);
        }
    }
    public abstract static sealed class FlowNode extends FlowElement permits Activity, Gateway, Event {
        private FlowNode(String id, String name, List<String> docs, List<String> questions) {
            super(id, name, docs, questions);
        }
    }
    public abstract static sealed class Activity extends FlowNode permits Task, SubProcess {
        private Activity(String id, String name, List<String> docs, List<String> questions) {
            super(id, name, docs, questions);
        }
    }
    public static final class Task extends Activity {
        public Task(String id, String name, List<String> docs, List<String> questions) {
            super(id, name, docs, questions);
        }
    }
    public static final class SubProcess extends Activity implements FlowElementsContainer {
        private final List<FlowElement> flowElements;
        private final List<LaneSet> laneSets;
        public SubProcess(String id, String name, List<String> docs, List<String> questions,
                          List<FlowElement> flowElements, List<LaneSet> laneSets) {
            super(id, name, docs, questions);
            this.flowElements = List.copyOf(flowElements);
            this.laneSets = List.copyOf(laneSets);
            validateScope(this);
        }
        public List<FlowElement> flowElements() { return flowElements; }
        public List<LaneSet> laneSets() { return laneSets; }
        /** An undefined subprocess has no immediate flow nodes; defined does not mean complete. */
        public boolean isDefined() { return !flowNodes().isEmpty(); }
    }
    public enum GatewayType { EXCLUSIVE, PARALLEL }
    public static final class Gateway extends FlowNode {
        private final GatewayType type;
        private final BpmnGatewayDirection direction;
        public Gateway(String id, String name, List<String> docs, List<String> questions,
                       GatewayType type, BpmnGatewayDirection direction) {
            super(id, name, docs, questions);
            this.type = Objects.requireNonNull(type);
            this.direction = Objects.requireNonNull(direction);
        }
        public GatewayType type() { return type; }
        public BpmnGatewayDirection direction() { return direction; }
    }
    public enum EventType { START, END }
    public static final class Event extends FlowNode {
        private final EventType type;
        public Event(String id, String name, List<String> docs, List<String> questions, EventType type) {
            super(id, name, docs, questions);
            this.type = Objects.requireNonNull(type);
        }
        public EventType type() { return type; }
    }
    /** Directed BPMN ordering relation, not an execution command or a containment edge. */
    public static final class SequenceFlow extends FlowElement {
        private final FlowNode source;
        private final FlowNode target;
        private final Optional<String> condition;
        public SequenceFlow(String id, String name, List<String> docs, List<String> questions,
                            FlowNode source, FlowNode target, Optional<String> condition) {
            super(id, name, docs, questions);
            this.source = Objects.requireNonNull(source);
            this.target = Objects.requireNonNull(target);
            this.condition = Objects.requireNonNull(condition);
        }
        public FlowNode source() { return source; }
        public FlowNode target() { return target; }
        /** Distinguishes no condition from an authored empty condition. */
        public Optional<String> condition() { return condition; }
    }

    private static void validateScope(FlowElementsContainer scope) {
        var nodes = Collections.newSetFromMap(new IdentityHashMap<FlowNode, Boolean>());
        nodes.addAll(scope.flowNodes());
        var assigned = Collections.newSetFromMap(new IdentityHashMap<FlowNode, Boolean>());
        for (var lane : scope.lanes()) for (var node : lane.flowNodeRefs()) {
            require(nodes.contains(node), "Invalid lane reference: " + node.id());
            require(assigned.add(node), "Multiple lane assignments not supported: " + node.id());
        }
        for (var flow : scope.sequenceFlows()) {
            require(nodes.contains(flow.source()), "Invalid flow reference: " + flow.id() + "/sourceRef");
            require(nodes.contains(flow.target()), "Invalid flow reference: " + flow.id() + "/targetRef");
        }
    }
    private static void collect(BaseElement element, Set<String> ids, Map<String, BaseElement> index) {
        addId(ids, element.id());
        index.put(element.id(), element);
        if (element instanceof FlowElementsContainer scope) {
            for (var set : scope.laneSets()) collect(set, ids, index);
            for (var child : scope.flowElements()) collect(child, ids, index);
        } else if (element instanceof LaneSet set) {
            for (var lane : set.lanes()) collect(lane, ids, index);
        }
    }
    private static void addId(Set<String> ids, String id) {
        require(id.matches("[A-Za-z_][A-Za-z0-9._-]*") && ids.add(id), "Invalid or duplicate ID: " + id);
    }
    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalArgumentException(message);
    }
}
