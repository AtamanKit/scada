import asyncio
from asyncua import Client

ENDPOINT = "opc.tcp://localhost:4840"

async def main():
    async with Client(ENDPOINT) as client:
        queue = [client.nodes.objects]
        seen = set()
        while queue:
            n = queue.pop(0)
            if n.nodeid in seen:
                continue
            seen.add(n.nodeid)
            try:
                val = await n.read_value()
                print("Found VARIABLE:", n.nodeid, "value:", val)
                break
            except Exception:
                children = await n.get_children()
                queue.extend(children)

if __name__ == "__main__":
    asyncio.run(main())
