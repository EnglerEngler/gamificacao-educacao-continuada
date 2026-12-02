import os,json,hmac
from pathlib import Path
from contextlib import asynccontextmanager
from fastapi import FastAPI, Header, HTTPException, Depends
from pydantic import BaseModel, Field, ConfigDict
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.metrics.pairwise import cosine_similarity
from model import train,predict,DATA

DOCUMENTS=json.loads((Path(__file__).parent/'documents.json').read_text())
vectorizer=TfidfVectorizer(strip_accents='unicode',ngram_range=(1,2))
matrix=vectorizer.fit_transform([d['text']+' '+d['courseTitle'] for d in DOCUMENTS])
@asynccontextmanager
async def lifespan(app):
 if not (DATA/'model.joblib').exists():train(42)
 yield
app=FastAPI(title='Aprende+ AF — ML e recuperação institucional',lifespan=lifespan)
def authorized(x_internal_token:str=Header(default='')):
 if not hmac.compare_digest(x_internal_token,os.getenv('AF_INTERNAL_TOKEN','af-local-internal-2026')):raise HTTPException(401,'Token interno inválido')
class Features(BaseModel):
 model_config=ConfigDict(allow_inf_nan=False)
 months:float=Field(ge=0,le=600)
 courses:int=Field(ge=0,le=500)
 grade:float=Field(ge=0,le=10)
 hours:float=Field(ge=0,le=80)
class Query(BaseModel):
 query:str=Field(min_length=1,max_length=1000)
@app.get('/health')
def health():return {'status':'ok','modelReady':(DATA/'model.joblib').exists()}
@app.post('/predict',dependencies=[Depends(authorized)])
def classify(f:Features):
 try:return predict([f.months,f.courses,f.grade,f.hours])
 except FileNotFoundError:raise HTTPException(503,'Treinamento inicial pendente')
@app.post('/retrieve',dependencies=[Depends(authorized)])
def retrieve(q:Query):
 scores=cosine_similarity(vectorizer.transform([q.query]),matrix)[0]
 chosen=sorted(range(len(scores)),key=lambda i:float(scores[i]),reverse=True)[:3]
 return {'method':'TF-IDF institucional','documents':[{**DOCUMENTS[i],'score':round(float(scores[i]),5)} for i in chosen if scores[i]>0], 'generation':'Spring AI no Core, após recuperação'}
