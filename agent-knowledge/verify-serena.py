import asyncio, json, os
from pathlib import Path
from mcp import ClientSession, StdioServerParameters
from mcp.client.stdio import stdio_client
root = Path(__file__).resolve().parents[1]
async def main():
    env = dict(os.environ, SERENA_HOME=str(root / '.agent-tools/serena/home'))
    params = StdioServerParameters(command=str(root / '.agent-tools/serena/venv/Scripts/serena.exe'), args=['start-mcp-server', '--context', 'codex', '--project', str(root), '--enable-web-dashboard', 'false', '--enable-gui-log-window', 'false'], env=env)
    with (root / '.agent-tools/serena/smoke.log').open('w', encoding='utf-8') as log:
        async with stdio_client(params, errlog=log) as (read, write):
            async with ClientSession(read, write) as session:
                await session.initialize()
                names = sorted(t.name for t in (await session.list_tools()).tools)
                print(json.dumps({'tools': names}))
                assert names == sorted(['find_symbol','get_symbols_overview','find_referencing_symbols','search_for_pattern']), names
                result = await session.call_tool('get_symbols_overview', {'relative_path': 'frontend/npv-web/src/App.tsx', 'depth': 0})
                print(result.model_dump_json()[:2500])
                assert not result.is_error
if __name__ == '__main__':
    asyncio.run(main())

