# client_subscribe.py
import asyncio
from asyncua import Client

ENDPOINT = "opc.tcp://localhost:4840"
NODEID = "ns=2;s=MyObject.MyVar"

class SubHandler:
    def datachange_notification(self, node, val, data):
        print("Data change:", node, "->", val)

async def main():
    async with Client(ENDPOINT) as client:
        node = client.get_node(NODEID)
        handler = SubHandler()
        sub = await client.create_subscription(250, handler)  # 250 ms publishing interval
        handle = await sub.subscribe_data_change(node)
        print("Subscribed; collecting updates for 10 seconds...")
        await asyncio.sleep(10)
        await sub.unsubscribe(handle)
        await sub.delete()

if __name__ == "__main__":
    asyncio.run(main())
