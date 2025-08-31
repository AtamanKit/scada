package com.example.opcualab;

import java.util.List;

import org.eclipse.milo.opcua.sdk.client.OpcUaClient;
import org.eclipse.milo.opcua.sdk.client.api.subscriptions.UaMonitoredItem;
import org.eclipse.milo.opcua.sdk.client.api.subscriptions.UaSubscription;
import org.eclipse.milo.opcua.stack.core.AttributeId;
import org.eclipse.milo.opcua.stack.core.types.builtin.DataValue;
import org.eclipse.milo.opcua.stack.core.types.builtin.NodeId;
import org.eclipse.milo.opcua.stack.core.types.builtin.QualifiedName;
import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.UShort;
import org.eclipse.milo.opcua.stack.core.types.builtin.unsigned.Unsigned;
import org.eclipse.milo.opcua.stack.core.types.enumerated.MonitoringMode;
import org.eclipse.milo.opcua.stack.core.types.enumerated.TimestampsToReturn;
import org.eclipse.milo.opcua.stack.core.types.structured.MonitoredItemCreateRequest;
import org.eclipse.milo.opcua.stack.core.types.structured.MonitoringParameters;
import org.eclipse.milo.opcua.stack.core.types.structured.ReadValueId;

public class ClientSubscribe {
    private static final String ENDPOINT = "opc.tcp://localhost:4840/opcua";
    private static final String NS_URI   = "urn:opcua-lab";

    public static void main(String[] args) throws Exception {
        OpcUaClient client = OpcUaClient.create(ENDPOINT);
        client.connect().get();

        UShort ns = client.getNamespaceTable()
                .getIndex(NS_URI)
                .orElseThrow(() -> new RuntimeException("Namespace not found: " + NS_URI));

        NodeId node = new NodeId(ns.intValue(), "MyObject.MyVar");

        UaSubscription sub = client.getSubscriptionManager().createSubscription(250.0).get();

        ReadValueId rvid = new ReadValueId(
            node,
            AttributeId.Value.uid(),
            null,
            QualifiedName.NULL_VALUE
        );

        MonitoringParameters params = new MonitoringParameters(
            Unsigned.uint(1),  // client handle
            250.0,             // sampling interval
            null,              // filter
            Unsigned.uint(10), // queue size
            true               // discard oldest
        );

        MonitoredItemCreateRequest req = new MonitoredItemCreateRequest(
            rvid, MonitoringMode.Reporting, params
        );

        UaSubscription.ItemCreationCallback onItem =
            (item, id) -> item.setValueConsumer(ClientSubscribe::onValue);

        List<UaMonitoredItem> items = sub.createMonitoredItems(
            TimestampsToReturn.Both,
            java.util.Arrays.asList(req),
            onItem
        ).get();

        System.out.println("Subscribed; collecting updates for 10 seconds...");
        Thread.sleep(10_000);

        sub.deleteMonitoredItems(items).get();
        client.getSubscriptionManager().deleteSubscription(sub.getSubscriptionId()).get();
        client.disconnect().get();
    }

    private static void onValue(UaMonitoredItem item, DataValue value) {
        System.out.println("Data change: " + item.getReadValueId().getNodeId() +
                           " -> " + (value.getValue() == null ? null : value.getValue().getValue()));
    }
}
