# client_write.py
import asyncio
from asyncua import Client

ENDPOINT = "opc.tcp://localhost:4840"
NODEID = "ns=2;s=MyObject.MyVar"

async def main():
    async with Client(ENDPOINT) as client:
        node = client.get_node(NODEID)
        before = await node.read_value()
        print("Before:", before)
        await node.write_value(1000)  # write any int
        after = await node.read_value()
        print("After :", after)

if __name__ == "__main__":
    asyncio.run(main())
