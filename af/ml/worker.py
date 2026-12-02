"""Consumidor com confirmação manual e resultados persistidos antes do ACK."""
import os,json,time,logging,tempfile
from pathlib import Path
import pika,httpx
from model import train,DATA
logging.basicConfig(level=logging.INFO)
TOKEN=os.getenv('AF_INTERNAL_TOKEN','af-local-internal-2026')
CORE=os.getenv('AF_CORE_URL','http://core:8080')

def callback(job,status,result=None):
 response=httpx.post(CORE+'/api/af/internal/training/'+job,headers={'X-Internal-Token':TOKEN},json={'status':status,'result':result},timeout=10)
 response.raise_for_status()

def work(ch,method,props,body):
 try:
  job=json.loads(body);from uuid import UUID
  id=str(UUID(job['id']));seed=int(job['seed'])
  if not 0<=seed<=1000000:raise ValueError('seed inválida')
 except Exception:
  logging.error('Mensagem inválida movida para DLQ');ch.basic_reject(method.delivery_tag,requeue=False);return
 try:
  path=DATA/'jobs'/f'{id}.json';path.parent.mkdir(parents=True,exist_ok=True)
  if path.exists():record=json.loads(path.read_text())
  else:
   callback(id,'EXECUTANDO')
   try:record={'status':'CONCLUIDO','result':train(seed)}
   except Exception:record={'status':'FALHOU','result':{'error':'Falha no treinamento; consulte os logs do worker'}}
   temp=path.with_suffix('.tmp');temp.write_text(json.dumps(record));temp.replace(path)
  callback(id,record['status'],record['result'])
  ch.basic_ack(method.delivery_tag);logging.info('Treinamento %s: %s',id,record['status'])
 except Exception:
  logging.warning('Core/infra indisponível; mensagem será reentregue',exc_info=False)
  time.sleep(2);ch.basic_nack(method.delivery_tag,requeue=True)

def main():
 while True:
  try:
   creds=pika.PlainCredentials(os.getenv('RABBIT_USER','af'),os.getenv('RABBIT_PASSWORD','af-rabbit-local'))
   c=pika.BlockingConnection(pika.ConnectionParameters(os.getenv('RABBIT_HOST','rabbitmq'),credentials=creds,heartbeat=60,blocked_connection_timeout=30))
   ch=c.channel();ch.queue_declare(queue='af.training.dead',durable=True)
   ch.queue_declare(queue='af.training',durable=True,arguments={'x-dead-letter-exchange':'','x-dead-letter-routing-key':'af.training.dead'})
   ch.basic_qos(prefetch_count=1);ch.basic_consume(queue='af.training',on_message_callback=work);ch.start_consuming()
  except Exception:logging.warning('Reconectando ao RabbitMQ');time.sleep(3)
if __name__=='__main__':main()
