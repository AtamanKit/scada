import asyncio
from asyncua import Client

ENDPOINT = "opc.tcp://localhost:4840"
NODEID = "ns=2;s=MyObject.MyVar"

async def main():
    async with Client(ENDPOINT) as client:
        node = client.get_node(NODEID)
        val = await node.read_value()
        print("MyVar =", val)

if __name__ == "__main__":
    asyncio.run(main())
