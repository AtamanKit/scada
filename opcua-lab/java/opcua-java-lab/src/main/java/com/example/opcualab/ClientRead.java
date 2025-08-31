package com.example.opcualab;

import org.eclipse.milo.opcua.sdk.client.OpcUaClient;
import org.eclipse.milo.opcua.stack.core.types.builtin.DataValue;
import org.eclipse.milo.opcua.stack.core.types.builtin.NodeId;
import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UShort;
import org.eclipse.milo.opcua.stack.core.types.enumerated.TimestampsToReturn;

public class ClientRead {
    private static final String ENDPOINT = "opc.tcp://localhost:4840/opcua";
    private static final String NS_URI   = "urn:opcua-lab";

    public static void main(String[] args) throws Exception {
        OpcUaClient client = OpcUaClient.create(ENDPOINT);
        client.connect().get();

        // Resolve the namespace index for our URI (don’t hardcode ns=2)
        UShort ns = client.getNamespaceTable()
                .getIndex(NS_URI)
                .orElseThrow(() -> new RuntimeException("Namespace not found: " + NS_URI));

        NodeId nodeId = new NodeId(ns.intValue(), "MyObject.MyVar");
        DataValue dv = client.readValue(0, TimestampsToReturn.Both, nodeId).get();

        System.out.println("NodeId  = " + nodeId);
        System.out.println("Status  = " + dv.getStatusCode());
        System.out.println("MyVar   = " + (dv.getValue() == null ? null : dv.getValue().getValue()));

        client.disconnect().get();
    }
}
