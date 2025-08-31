package com.example.opcualab;

import java.util.Set;
import java.util.concurrent.TimeUnit;

import org.eclipse.milo.opcua.sdk.server.OpcUaServer;
import org.eclipse.milo.opcua.sdk.server.api.ManagedNamespaceWithLifecycle;
import org.eclipse.milo.opcua.sdk.server.api.config.OpcUaServerConfig;
import org.eclipse.milo.opcua.sdk.server.nodes.UaFolderNode;
import org.eclipse.milo.opcua.sdk.server.nodes.UaVariableNode;

// these two are needed for the no-op subscription callbacks:
import org.eclipse.milo.opcua.sdk.server.api.DataItem;
import org.eclipse.milo.opcua.sdk.server.api.MonitoredItem;

import org.eclipse.milo.opcua.stack.core.Identifiers;
import org.eclipse.milo.opcua.stack.core.types.builtin.DataValue;
import org.eclipse.milo.opcua.stack.core.types.builtin.LocalizedText;
import org.eclipse.milo.opcua.stack.core.types.builtin.NodeId;
import org.eclipse.milo.opcua.stack.core.types.builtin.QualifiedName;
import org.eclipse.milo.opcua.stack.core.types.builtin.Variant;
import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UShort;
import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.Unsigned;
import org.eclipse.milo.opcua.stack.core.types.enumerated.MessageSecurityMode;
import org.eclipse.milo.opcua.stack.core.types.enumerated.UserTokenType;
import org.eclipse.milo.opcua.stack.core.types.structured.UserTokenPolicy;
import org.eclipse.milo.opcua.stack.server.EndpointConfiguration;

public class UaDemoServer {

    private static final String NS_URI = "urn:opcua-lab";
    private static final int PORT = 4840;

    public static void main(String[] args) throws Exception {
        // Endpoint: opc.tcp://localhost:4840/opcua (Anonymous, no security)
        EndpointConfiguration ep = EndpointConfiguration.newBuilder()
            .setBindAddress("0.0.0.0")
            .setHostname("localhost")
            .setBindPort(PORT)
            .setPath("/opcua")
            .setSecurityMode(MessageSecurityMode.None)
            .addTokenPolicies(new UserTokenPolicy("anonymous", UserTokenType.Anonymous, null, null, null))
            .build();

        OpcUaServerConfig config = OpcUaServerConfig.builder()
            .setApplicationUri(NS_URI)
            .setApplicationName(LocalizedText.english("OPC UA Lab Server"))
            .setProductUri("urn:opcua-lab:server")
            .setEndpoints(Set.of(ep))
            .build();

        OpcUaServer server = new OpcUaServer(config);

        // Create and initialize our namespace WITHOUT using getNamespaceManager()
        LabNamespace lab = new LabNamespace(server, NS_URI);
        lab.init();  // manually initialize nodes and the incrementer

        server.startup().get();
        System.out.println("Server up at opc.tcp://localhost:" + PORT + "/opcua");

        Thread.currentThread().join();
    }

    /**
     * Minimal namespace that creates:
     *   - Folder  : ns=2;s=MyObject
     *   - Variable: ns=2;s=MyObject.MyVar (Int32, RW, starts at 42, increments every 1s)
     *
     * We extend ManagedNamespaceWithLifecycle just to get a NodeContext/NodeManager,
     * and we manually init() so we don’t rely on getNamespaceManager().
     */
    static final class LabNamespace extends ManagedNamespaceWithLifecycle {
        private final OpcUaServer server;
        private final int nsIndex;
        private UaVariableNode myVar;

        LabNamespace(OpcUaServer server, String uri) {
            super(server, uri);
            this.server = server;
            // Ensure URI is in the namespace table and record the index.
            UShort ns = server.getNamespaceTable().addUri(uri);
            this.nsIndex = ns.intValue();
        }

        /** One-shot initializer (no framework callbacks). */
        void init() {
            // Folder: MyObject
            UaFolderNode myObject = new UaFolderNode(
                getNodeContext(),
                new NodeId(nsIndex, "MyObject"),
                new QualifiedName(nsIndex, "MyObject"),
                LocalizedText.english("MyObject")
            );
            getNodeManager().addNode(myObject);

            // Variable: MyVar (Int32 = 42), read+write (0x03)
            myVar = UaVariableNode.builder(getNodeContext())
                .setNodeId(new NodeId(nsIndex, "MyObject.MyVar"))
                .setBrowseName(new QualifiedName(nsIndex, "MyVar"))
                .setDisplayName(LocalizedText.english("MyVar"))
                .setDataType(Identifiers.Int32)
                .setTypeDefinition(Identifiers.BaseDataVariableType)
                .build();

            myVar.setValue(new DataValue(new Variant(42)));
            myVar.setAccessLevel(Unsigned.ubyte(0x03));      // CurrentRead | CurrentWrite
            myVar.setUserAccessLevel(Unsigned.ubyte(0x03));

            getNodeManager().addNode(myVar);
            myObject.addOrganizes(myVar);

            System.out.println("Object NodeId  : " + myObject.getNodeId());
            System.out.println("Variable NodeId: " + myVar.getNodeId());

            // Increment every second
            server.getScheduledExecutorService().scheduleAtFixedRate(() -> {
                try {
                    int current = (Integer) myVar.getValue().getValue().getValue();
                    myVar.setValue(new DataValue(new Variant(current + 1)));
                } catch (Throwable t) {
                    t.printStackTrace();
                }
            }, 1, 1, TimeUnit.SECONDS);
        }

        // ---- Your Milo build requires these MonitoredItemServices methods ----
        @Override public void onDataItemsCreated(java.util.List<DataItem> items) {}
        @Override public void onDataItemsModified(java.util.List<DataItem> items) {}
        @Override public void onDataItemsDeleted(java.util.List<DataItem> items) {}
        @Override public void onMonitoringModeChanged(java.util.List<MonitoredItem> items) {}
    }
}
