package local.dev.mavenproject7process;

public enum BpmnExtensionType {
    OPEN_QUESTION("question");
    public static final String NAMESPACE = "urn:process-understanding:open-questions";
    public final String xmlName;
    BpmnExtensionType(String xmlName) { this.xmlName = xmlName; }
}
