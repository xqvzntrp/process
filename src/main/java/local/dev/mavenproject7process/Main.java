package local.dev.mavenproject7process;

import java.nio.file.Path;
import java.util.*;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;

/** Version 1.0. DOM is the in-memory model. */
public class Main {
    static final String NS = BpmnElementType.NAMESPACE;
    static final Set<String> IDS = Set.of("process", "laneSet", "lane", "startEvent", "endEvent", "task", "subProcess", "exclusiveGateway", "parallelGateway", "sequenceFlow");
    static final Set<String> NODES = Set.of("startEvent", "task", "subProcess", "endEvent", "exclusiveGateway", "parallelGateway");
    static final Map<String, Set<String>> CHILDREN = Map.ofEntries(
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
    static final Map<String, Set<String>> ATTRS = Map.ofEntries(
        Map.entry("definitions", Set.of("targetNamespace", "id")),
        Map.entry("process", Set.of("id", "name", "isExecutable")),
        Map.entry("laneSet", Set.of("id")), Map.entry("lane", Set.of("id", "name")),
        Map.entry("subProcess", Set.of("id", "name")), Map.entry("task", Set.of("id", "name")), Map.entry("startEvent", Set.of("id", "name")),
        Map.entry("endEvent", Set.of("id", "name")),
        Map.entry("exclusiveGateway", Set.of("id", "name", "gatewayDirection")),
        Map.entry("parallelGateway", Set.of("id", "name", "gatewayDirection")),
        Map.entry("sequenceFlow", Set.of("id", "sourceRef", "targetRef", "name")));
    static List<Element> children(Element e) {
        List<Element> result = new ArrayList<>();
        for (Node n = e.getFirstChild(); n != null; n = n.getNextSibling())
            if (n instanceof Element child) result.add(child);
        return result;
    }
    static List<Element> children(Element e, String name) {
        return children(e).stream().filter(c -> name.equals(c.getLocalName())).toList();
    }
    static String id(Element e) { return e.getAttribute("id"); }
    static String name(Element e) { return e.getAttribute("name"); }
    static String label(Element e) { return name(e).isBlank() ? "[" + id(e) + "]" : name(e) + " [" + id(e) + "]"; }
    static String content(Element e) { return e.getTextContent().strip().replaceAll("\\s+", " "); }
    static void require(boolean ok, String message) { if (!ok) throw new IllegalArgumentException(message); }
    static void validate(Element e, Set<String> ids) {
        String type = e.getLocalName();
        boolean question = BpmnExtensionType.OPEN_QUESTION.xmlName.equals(type);
        require(question ? BpmnExtensionType.NAMESPACE.equals(e.getNamespaceURI()) : NS.equals(e.getNamespaceURI()), "Unsupported namespace: " + e.getTagName());
        require(question || Arrays.stream(BpmnElementType.values()).anyMatch(t -> t.xmlName.equals(type)), "Unsupported element: " + type);
        require(ATTRS.containsKey(type) || Set.of("documentation", "extensionElements", "flowNodeRef", "question", "conditionExpression").contains(type), "Unsupported element: " + type);
        if (type.equals("exclusiveGateway") || type.equals("parallelGateway")) BpmnGatewayDirection.fromXml(e.getAttribute("gatewayDirection"));
        require(children(e,"extensionElements").size() <= 1, "Multiple extensionElements: " + id(e));
        if (type.equals("sequenceFlow")) require(children(e,"conditionExpression").size() <= 1, "Multiple conditions: " + id(e));
        if (IDS.contains(type)) require(!id(e).isBlank(), "Missing ID: " + type);
        if (e.hasAttribute("id")) require(id(e).matches("[A-Za-z_][A-Za-z0-9._-]*") && ids.add(id(e)), "Invalid or duplicate ID: " + id(e));
        for (int i=0; i<e.getAttributes().getLength(); i++) {
            Node a=e.getAttributes().item(i);
            if (XMLConstants.XMLNS_ATTRIBUTE_NS_URI.equals(a.getNamespaceURI())) continue;
            require(a.getNamespaceURI()==null && ATTRS.getOrDefault(type, Set.of()).contains(a.getNodeName()), "Unsupported attribute: " + type + "/" + a.getNodeName());
        }
        for (Element c : children(e)) {
            require(CHILDREN.getOrDefault(type, Set.of()).contains(c.getLocalName()), "Unsupported child: " + type + "/" + c.getTagName());
            validate(c, ids);
        }
        if (!Set.of("documentation", "flowNodeRef", "question", "conditionExpression").contains(type))
            for (Node n=e.getFirstChild(); n!=null; n=n.getNextSibling())
                if (n.getNodeType()==Node.TEXT_NODE || n.getNodeType()==Node.CDATA_SECTION_NODE)
                    require(n.getTextContent().isBlank(), "Unexpected text in " + type);
    }
    static List<String> questions(Element e) {
        return children(e,"extensionElements").stream().flatMap(x -> children(x,"question").stream()).map(Main::content).toList();
    }
    // Wrap question text at 48 characters, keeping the continuation aligned.
    static String wrapQuestion(String text) {
        return wrapText(text, 48, "        ");
    }
    static String wrapText(String text, int width, String indent) {
        var result = new StringBuilder();
        int length = 0;
        for (String word : text.split(" ")) {
            if (length > 0 && length + 1 + word.length() > width) {
                result.append("\n").append(indent); length = 0;
            }
            if (length > 0) { result.append(' '); length++; }
            result.append(word); length += word.length();
        }
        return result.toString();
    }
    // Remove surrounding blank lines and common XML indentation only.
    static void documentation(StringBuilder out, Element doc, String indent) {
        var lines = new ArrayList<>(Arrays.asList(doc.getTextContent().split("\\R", -1)));
        while (!lines.isEmpty() && lines.getFirst().isBlank()) lines.removeFirst();
        while (!lines.isEmpty() && lines.getLast().isBlank()) lines.removeLast();
        int common = lines.stream().filter(l -> !l.isBlank())
            .mapToInt(l -> l.length() - l.stripLeading().length()).min().orElse(0);
        for (String line : lines) {
            if (!line.isBlank()) out.append(indent).append(line.substring(common));
            out.append('\n');
        }
    }
    static void details(StringBuilder out, Element e) {
        var docs=children(e,"documentation");
        if (!docs.isEmpty()) { out.append("    Documentation:\n"); for (int i=0;i<docs.size();i++) { if(i>0) out.append('\n'); documentation(out,docs.get(i),"      "); } }
        var conditions=children(e,"conditionExpression");
        if (!conditions.isEmpty()) out.append("    Condition:\n      ").append(content(conditions.getFirst())).append('\n');
        var qs=questions(e);
        if (!qs.isEmpty()) { out.append("    Open Questions:\n"); for (var q:qs) out.append("      - ").append(wrapQuestion(q)).append('\n'); }
    }
    static boolean defined(Element p) { return children(p).stream().anyMatch(e -> NODES.contains(e.getLocalName())); }
    static String print(Element p, String path) {
        var nodes=new LinkedHashMap<String,Element>();
        for (var e:children(p)) if (NODES.contains(e.getLocalName())) nodes.put(id(e),e);
        var lanes=new ArrayList<Element>();
        for (var ls:children(p,"laneSet")) lanes.addAll(children(ls,"lane"));
        var assignments=new HashMap<String,Element>();
        for (var lane:lanes) for (var ref:children(lane,"flowNodeRef")) {
            String key=content(ref); require(nodes.containsKey(key),"Invalid lane reference: "+key);
            require(assignments.putIfAbsent(key,lane)==null,"Multiple lane assignments not supported: "+key);
        }
        var flows=children(p,"sequenceFlow");
        for (var f:flows) for (String attr:List.of("sourceRef","targetRef")) require(nodes.containsKey(f.getAttribute(attr)),"Invalid flow reference: "+id(f)+"/"+attr);
        var out=new StringBuilder(p.getLocalName().equals("process") ? "PROCESS: " : "SUBPROCESS: ").append(name(p).isBlank()?"["+id(p)+"]":name(p)).append("\nID: ").append(id(p)).append("\nPATH: ").append(path).append('\n');
        var docs=children(p,"documentation");
        if (!docs.isEmpty()) {out.append("\nDOCUMENTATION\n\n"); for(int i=0;i<docs.size();i++) { if(i>0) out.append('\n'); documentation(out,docs.get(i),"  "); }}
        var qs=questions(p);
        if (!qs.isEmpty()) {out.append("\nOPEN QUESTIONS\n\n"); for(var q:qs) out.append("  - ").append(q).append('\n');}
        if(!lanes.isEmpty()) {out.append("\nLANES\n\n"); for(var lane:lanes) out.append("  ").append(label(lane)).append('\n');}
        if(!nodes.isEmpty()) {out.append("\nFLOW NODES\n"); for(var e:nodes.values()) {
            String type=switch(e.getLocalName()) {case "subProcess" -> "Subprocess"; case "startEvent" -> "Start Event"; case "endEvent" -> "End Event"; case "exclusiveGateway" -> "Exclusive Gateway"; case "parallelGateway" -> "Parallel Gateway"; default -> "Task";};
            out.append("\n  [").append(id(e)).append("]\n    Type: ").append(type).append('\n');
            if(!name(e).isBlank()) out.append("    Name: ").append(name(e)).append('\n');
            if(assignments.containsKey(id(e))) out.append("    Lane: ").append(label(assignments.get(id(e)))).append('\n');
            if (Set.of("exclusiveGateway", "parallelGateway").contains(e.getLocalName())) {
                var direction = BpmnGatewayDirection.fromXml(e.getAttribute("gatewayDirection"));
                out.append("    Direction: ").append(direction.xmlName).append("\n    Semantics:\n      ").append(e.getLocalName().equals("parallelGateway") ? direction.parallelSemantics : direction.exclusiveSemantics).append('\n');
            }
            if (e.getLocalName().equals("subProcess")) out.append("    Internal Process: ").append(defined(e)?"Defined":"Undefined").append('\n');
            details(out,e);
        }}
        if(!flows.isEmpty()) {out.append("\nSEQUENCE FLOWS\n"); for(var f:flows) {
            out.append("\n  [").append(id(f)).append("]\n    ").append(label(nodes.get(f.getAttribute("sourceRef")))).append("\n      ").append(name(f).isBlank()?"->":"--["+name(f)+"]-->").append(' ').append(label(nodes.get(f.getAttribute("targetRef")))).append('\n'); details(out,f);
        }}
        if (p.getLocalName().equals("subProcess") && !defined(p)) out.append("\nINTERNAL PROCESS\n\n  Undefined.\n");
        for (var sub:children(p,"subProcess")) out.append("\n\n==================================================\n\n").append(print(sub,path+"\n      > "+label(sub)));
        return out.toString();
    }
    public static void main(String[] args) {
        try {
            require(args.length<=1,"Usage: java -jar bpmn-process-understanding.jar [BPMN XML file]");
            Path input = Path.of(args.length == 0
                ? "examples/references/reference-001/001-order-intake.xml" : args[0]);
            if (args.length == 0) {
                System.err.println("No BPMN XML file supplied; using example: " + input);
            }
            var factory=DocumentBuilderFactory.newInstance(); factory.setNamespaceAware(true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING,true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, ""); factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            var root=factory.newDocumentBuilder().parse(input.toFile()).getDocumentElement();
            require("definitions".equals(root.getLocalName()),"Expected BPMN definitions"); validate(root,new HashSet<>());
            require(!root.getAttribute("targetNamespace").isBlank(),"Missing targetNamespace");
            var processes=children(root,"process"); require(processes.size()==1,"Expected exactly one process");
            var p=processes.getFirst(); require(Set.of("", "false", "0").contains(p.getAttribute("isExecutable")),"Only non-executable models supported");
            System.out.write(print(p,label(p)).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch(Exception e) { System.err.println("ERROR: "+e.getMessage()); System.exit(1); }
    }
}
