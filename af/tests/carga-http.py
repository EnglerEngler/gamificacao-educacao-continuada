import asyncio,base64,json,time
async def main():
 auth=base64.b64encode(b'aluno:aluno-af-2026').decode();body=b'{"months":12,"courses":4,"grade":8,"hours":6}'
 request=(f'POST /api/af/assessments HTTP/1.1\r\nHost: localhost\r\nAuthorization: Basic {auth}\r\nContent-Type: application/json\r\nContent-Length: {len(body)}\r\nConnection: close\r\n\r\n').encode()+body
 async def one():
  t=time.monotonic()
  try:
   reader,writer=await asyncio.wait_for(asyncio.open_connection('127.0.0.1',3000),30);writer.write(request);await writer.drain();line=await asyncio.wait_for(reader.readline(),30);await reader.read();writer.close();await writer.wait_closed();return int(line.split()[1]),time.monotonic()-t
  except Exception:return 0,time.monotonic()-t
 results=await asyncio.gather(*(one() for _ in range(300)));ok=sorted(t for s,t in results if s==200);print(json.dumps({'concurrent_users':300,'successful':len(ok),'failed':300-len(ok),'p95_seconds':round(ok[284],4) if len(ok)>=285 else None,'max_seconds':round(max((t for s,t in results)),4)},indent=2))
asyncio.run(main())
