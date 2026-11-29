package local.dev.mavenproject7process;

public enum BpmnElementType {
    DEFINITIONS("definitions"), PROCESS("process"), START_EVENT("startEvent"),
    END_EVENT("endEvent"), TASK("task"), SUB_PROCESS("subProcess"),
    EXCLUSIVE_GATEWAY("exclusiveGateway"), PARALLEL_GATEWAY("parallelGateway"),
    SEQUENCE_FLOW("sequenceFlow"), LANE_SET("laneSet"), LANE("lane"),
    FLOW_NODE_REF("flowNodeRef"), DOCUMENTATION("documentation"),
    CONDITION_EXPRESSION("conditionExpression"), EXTENSION_ELEMENTS("extensionElements");
    public static final String NAMESPACE = "http://www.omg.org/spec/BPMN/20100524/MODEL";
    public final String xmlName;
    BpmnElementType(String xmlName) { this.xmlName = xmlName; }
}
