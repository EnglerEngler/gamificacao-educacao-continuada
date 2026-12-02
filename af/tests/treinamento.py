"""Solicita treinamento e aguarda término pela API; requer fila e worker ativos."""
import base64
import json
import os
import time
import urllib.request
import uuid

base=os.getenv('AF_BASE_URL','http://127.0.0.1:3000')+'/api/af/training'
credential=base64.b64encode(('gestor:'+os.getenv('AF_ADMIN_PASSWORD','gestor-af-2026')).encode()).decode()
headers={'Authorization':'Basic '+credential,'Content-Type':'application/json'}
id=str(uuid.uuid4())
request=urllib.request.Request(base,data=json.dumps({'requestId':id,'seed':43}).encode(),headers=headers)
with urllib.request.urlopen(request,timeout=10) as response:
    assert response.status == 202
    print('Solicitação aceita:',id,flush=True)
for _ in range(90):
    with urllib.request.urlopen(urllib.request.Request(base+'/'+id,headers=headers),timeout=10) as response:
        job=json.load(response)
    if job['status'] in ('CONCLUIDO','FALHOU'):
        print(json.dumps({'status':job['status'],'progress':job['progress'],'events':[event['status'] for event in job['events']],'result':job.get('result')},ensure_ascii=False,indent=2))
        if job['status'] != 'CONCLUIDO':raise SystemExit(1)
        break
    time.sleep(1)
else:raise SystemExit('Treinamento não terminou em 90 segundos')
