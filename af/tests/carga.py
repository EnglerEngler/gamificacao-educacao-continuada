"""Mede 300 classificações concorrentes pela API; requer a pilha ativa."""
import asyncio
import json
import os
import statistics
import time
import httpx

async def main():
    total = int(os.getenv('AF_CONCURRENCY', '300'))
    url = os.getenv('AF_BASE_URL', 'http://127.0.0.1:3000') + '/api/af/assessments'
    limits = httpx.Limits(max_connections=total, max_keepalive_connections=total)
    async with httpx.AsyncClient(auth=('aluno', os.getenv('AF_STUDENT_PASSWORD', 'aluno-af-2026')), timeout=90, limits=limits) as client:
        async def call():
            started = time.monotonic()
            try:
                response = await client.post(url, json={'months':12,'courses':4,'grade':8,'hours':6})
                return {'status':response.status_code, 'seconds':round(time.monotonic()-started,4)}
            except httpx.HTTPError:
                return {'status':0, 'seconds':round(time.monotonic()-started,4)}
        results = await asyncio.gather(*(call() for _ in range(total)))
    successes = sorted(item['seconds'] for item in results if item['status']==200)
    p95 = successes[max(0, (95*len(successes)+99)//100-1)] if successes else None
    summary = {'concurrent_users':total,'successful':len(successes),'failed':total-len(successes),'p95_seconds':p95,'max_seconds':max((item['seconds'] for item in results),default=None),'rnf01_satisfied':len(successes)==total and p95 is not None and p95<=2}
    print(json.dumps(summary,ensure_ascii=False,indent=2))

if __name__=='__main__':asyncio.run(main())
