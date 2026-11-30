package local.dev.mavenproject7process;

import java.nio.file.Path;
import java.util.*;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;

import local.dev.mavenproject7process.ProcessModel.*;

/** Reads and validates the supported XML profile; DOM never escapes this boundary. */
public final class BpmnParser {
    private static final String NS = BpmnElementType.NAMESPACE;
    private static final Set<String> IDS = Set.of("process", "laneSet", "lane", "startEvent", "endEvent", "task", "subProcess", "exclusiveGateway", "parallelGateway", "sequenceFlow");
    private static final Set<String> NODES = Set.of("startEvent", "task", "subProcess", "endEvent", "exclusiveGateway", "parallelGateway");
    private static final Map<String, Set<String>> CHILDREN = Map.ofEntries(
        Map.entry("definitions", Set.of("process")),
        Map.entry("process", Set.of("documentation", "extensionElements", "laneSet", "startEvent", "task", "subProcess", "endEvent", "exclusiveGateway", "parallelGateway", "sequenceFlow")),
        Map.entry("subProcess", Set.of("documentation", "extensionElements", "laneSet", "startEvent", "task", "subProcess", "endEvent", "exclusiveGateway", "parallelGateway", "sequenceFlow")),
        Map.entry("laneSet", Set.of("lane")), Map.entry("lane", Set.of("flowNodeRef")),
        Map.entry("task", Set.of("documentation", "extensionElements")),
        Map.entry("startEvent", Set.of("documentation", "extensionElements")),
        Map.entry("endEvent", Set.of("documentation", "extensionElements")),
        Map.entry("exclusiveGateway", Set.of("documentation", "extensionElements")),
        Map.entry("parallelGateway", Set.of("documentation", "extensionElements")),
        Map.entry("sequenceFlow", Set.of("documentation", "extensionElements", "conditionExpression")),
        Map.entry("extensionElements", Set.of("question")));
    private static final Map<String, Set<String>> ATTRS = Map.ofEntries(
        Map.entry("definitions", Set.of("targetNamespace", "id")),
        Map.entry("process", Set.of("id", "name", "isExecutable")),
        Map.entry("laneSet", Set.of("id")), Map.entry("lane", Set.of("id", "name")),
        Map.entry("subProcess", Set.of("id", "name")), Map.entry("task", Set.of("id", "name")), Map.entry("startEvent", Set.of("id", "name")),
        Map.entry("endEvent", Set.of("id", "name")),
        Map.entry("exclusiveGateway", Set.of("id", "name", "gatewayDirection")),
        Map.entry("parallelGateway", Set.of("id", "name", "gatewayDirection")),
        Map.entry("sequenceFlow", Set.of("id", "sourceRef", "targetRef", "name")));
    private static List<Element> children(Element e) {
        List<Element> result = new ArrayList<>();
        for (Node n = e.getFirstChild(); n != null; n = n.getNextSibling())
            if (n instanceof Element child) result.add(child);
        return result;
    }
    private static List<Element> children(Element e, String name) {
        return children(e).stream().filter(c -> name.equals(c.getLocalName())).toList();
    }
    private static String id(Element e) { return e.getAttribute("id"); }
    private static String name(Element e) { return e.getAttribute("name"); }
    private static String content(Element e) { return e.getTextContent().strip().replaceAll("\\s+", " "); }
    private static void require(boolean ok, String message) { if (!ok) throw new IllegalArgumentException(message); }
    private static void validate(Element element, Set<String> ids) {
        String type = element.getLocalName();
        boolean question = BpmnExtensionType.OPEN_QUESTION.xmlName.equals(type);
        require(question ? BpmnExtensionType.NAMESPACE.equals(element.getNamespaceURI())
                : NS.equals(element.getNamespaceURI()), "Unsupported namespace: " + element.getTagName());
        require(question || Arrays.stream(BpmnElementType.values()).anyMatch(t -> t.xmlName.equals(type)),
                "Unsupported element: " + type);
        if (type.equals("exclusiveGateway") || type.equals("parallelGateway"))
            BpmnGatewayDirection.fromXml(element.getAttribute("gatewayDirection"));
        require(children(element, "extensionElements").size() <= 1, "Multiple extensionElements: " + id(element));
        if (type.equals("sequenceFlow"))
            require(children(element, "conditionExpression").size() <= 1, "Multiple conditions: " + id(element));
        if (IDS.contains(type)) require(!id(element).isBlank(), "Missing ID: " + type);
        if (element.hasAttribute("id"))
            require(id(element).matches("[A-Za-z_][A-Za-z0-9._-]*") && ids.add(id(element)),
                    "Invalid or duplicate ID: " + id(element));
        for (int i = 0; i < element.getAttributes().getLength(); i++) {
            Node attribute = element.getAttributes().item(i);
            if (XMLConstants.XMLNS_ATTRIBUTE_NS_URI.equals(attribute.getNamespaceURI())) continue;
            require(attribute.getNamespaceURI() == null
                    && ATTRS.getOrDefault(type, Set.of()).contains(attribute.getNodeName()),
                    "Unsupported attribute: " + type + "/" + attribute.getNodeName());
        }
        for (Element child : children(element)) {
            require(CHILDREN.getOrDefault(type, Set.of()).contains(child.getLocalName()),
                    "Unsupported child: " + type + "/" + child.getTagName());
            validate(child, ids);
        }
        if (!Set.of("documentation", "flowNodeRef", "question", "conditionExpression").contains(type)) {
            for (Node node = element.getFirstChild(); node != null; node = node.getNextSibling()) {
                if (node.getNodeType() == Node.TEXT_NODE || node.getNodeType() == Node.CDATA_SECTION_NODE)
                    require(node.getTextContent().isBlank(), "Unexpected text in " + type);
            }
        }
    }
    private static List<String> questions(Element e) {
        return children(e,"extensionElements").stream().flatMap(x -> children(x,"question").stream()).map(BpmnParser::content).toList();
    }
    private static List<String> documentation(Element e) {
        return children(e, "documentation").stream().map(doc -> {
            var lines = new ArrayList<>(Arrays.asList(doc.getTextContent().split("\\R", -1)));
            while (!lines.isEmpty() && lines.getFirst().isBlank()) lines.removeFirst();
            while (!lines.isEmpty() && lines.getLast().isBlank()) lines.removeLast();
            int common = lines.stream().filter(l -> !l.isBlank())
                .mapToInt(l -> l.length() - l.stripLeading().length()).min().orElse(0);
            return String.join("\n", lines.stream().map(l -> l.isBlank() ? "" : l.substring(common)).toList());
        }).toList();
    }

    /** Parses a local file; throws on invalid profile or references, before any presentation. */
    public ProcessModel parse(Path input) throws java.io.IOException,
            javax.xml.parsers.ParserConfigurationException, org.xml.sax.SAXException {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        var builder = factory.newDocumentBuilder();
        // Let library callers decide how to report diagnostics; never print from the parser.
        builder.setErrorHandler(new org.xml.sax.helpers.DefaultHandler() {
            @Override public void error(org.xml.sax.SAXParseException e) throws org.xml.sax.SAXException { throw e; }
            @Override public void fatalError(org.xml.sax.SAXParseException e) throws org.xml.sax.SAXException { throw e; }
        });
        var root = builder.parse(input.toFile()).getDocumentElement();
        require("definitions".equals(root.getLocalName()), "Expected BPMN definitions");
        validate(root, new HashSet<>());
        require(!root.getAttribute("targetNamespace").isBlank(), "Missing targetNamespace");
        var processes = children(root, "process");
        require(processes.size() == 1, "Expected exactly one process");
        var process = processes.getFirst();
        require(Set.of("", "false", "0").contains(process.getAttribute("isExecutable")), "Only non-executable models supported");
        return new ProcessModel(id(root), root.getAttribute("targetNamespace"),
                (ProcessModel.Process) container(process));
    }

    private static FlowElementsContainer container(Element p) {
        var nodes = new LinkedHashMap<String, FlowNode>();
        for (var e : children(p)) if (NODES.contains(e.getLocalName())) {
            var docs = documentation(e);
            var qs = questions(e);
            FlowNode node = switch (e.getLocalName()) {
                case "subProcess" -> (SubProcess) container(e);
                case "task" -> new Task(id(e), name(e), docs, qs);
                case "startEvent", "endEvent" -> new Event(id(e), name(e), docs, qs,
                        e.getLocalName().equals("startEvent") ? EventType.START : EventType.END);
                case "exclusiveGateway", "parallelGateway" -> new Gateway(id(e), name(e), docs, qs,
                        e.getLocalName().equals("exclusiveGateway") ? GatewayType.EXCLUSIVE : GatewayType.PARALLEL,
                        BpmnGatewayDirection.fromXml(e.getAttribute("gatewayDirection")));
                default -> throw new IllegalArgumentException("Unsupported flow node: " + e.getLocalName());
            };
            nodes.put(node.id(), node);
        }
        var sets = new ArrayList<LaneSet>();
        for (var ls : children(p, "laneSet")) {
            var lanes = new ArrayList<Lane>();
            for (var lane : children(ls, "lane")) {
                var refs = new ArrayList<FlowNode>();
                for (var ref : children(lane, "flowNodeRef")) {
                    String key = content(ref);
                    require(nodes.containsKey(key), "Invalid lane reference: " + key);
                    refs.add(nodes.get(key));
                }
                lanes.add(new Lane(id(lane), name(lane), refs));
            }
            sets.add(new LaneSet(id(ls), lanes));
        }
        var elements = new ArrayList<FlowElement>();
        for (var e : children(p)) {
            if (NODES.contains(e.getLocalName())) elements.add(nodes.get(id(e)));
            else if (e.getLocalName().equals("sequenceFlow")) {
                for (String attr : List.of("sourceRef", "targetRef"))
                    require(nodes.containsKey(e.getAttribute(attr)), "Invalid flow reference: " + id(e) + "/" + attr);
                var conditions = children(e, "conditionExpression");
                elements.add(new SequenceFlow(id(e), name(e), documentation(e), questions(e),
                        nodes.get(e.getAttribute("sourceRef")), nodes.get(e.getAttribute("targetRef")),
                        conditions.isEmpty() ? Optional.empty() : Optional.of(content(conditions.getFirst()))));
            }
        }
        return p.getLocalName().equals("process")
                ? new ProcessModel.Process(id(p), name(p), documentation(p), questions(p), elements, sets)
                : new SubProcess(id(p), name(p), documentation(p), questions(p), elements, sets);
    }
}
