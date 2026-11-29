package local.dev.mavenproject7process;

public enum BpmnGatewayDirection {
    UNSPECIFIED("Unspecified", "Represents exclusive routing without a declared direction.", "Represents parallel routing without a declared direction."),
    DIVERGING("Diverging", "Selects one outgoing path.", "Activates all outgoing paths."),
    CONVERGING("Converging", "Continues on an incoming path without synchronization.", "Synchronizes all incoming paths."),
    MIXED("Mixed", "Merges incoming paths without synchronization and selects one outgoing path.", "Synchronizes all incoming paths and activates all outgoing paths.");

    public final String xmlName;
    public final String exclusiveSemantics;
    public final String parallelSemantics;
    BpmnGatewayDirection(String xmlName, String exclusiveSemantics, String parallelSemantics) {
        this.xmlName = xmlName;
        this.exclusiveSemantics = exclusiveSemantics;
        this.parallelSemantics = parallelSemantics;
    }
    public static BpmnGatewayDirection fromXml(String value) {
        if (value.isEmpty()) return UNSPECIFIED;
        for (var direction : values()) if (direction.xmlName.equals(value)) return direction;
        throw new IllegalArgumentException("Unsupported gateway direction: " + value);
    }
}
