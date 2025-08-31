import asyncio
from asyncua import Server, ua


async def main():
    server = Server()
    await server.init()
    server.set_endpoint("opc.tcp://0.0.0.0:4840")

    idx = await server.register_namespace("urn:opcua-lab")

    obj = await server.nodes.objects.add_object(ua.NodeId("MyObject", idx), "MyObject")
    var = await obj.add_variable(ua.NodeId("MyObject.MyVar", idx), "MyVar", 42)
    await var.set_writable()

    print("Server up at opc.tcp://localhost:4840")
    print("Object NodeId :", obj.nodeid)
    print("Variable NodeId:", var.nodeid)


    async with server:
        while True:
            current = await var.read_value()
            await var.write_value(current + 1)
            await asyncio.sleep(1)

if __name__ == "__main__":
    asyncio.run(main())
