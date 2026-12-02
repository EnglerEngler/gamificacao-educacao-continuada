"""Modelo real treinado em dados sintéticos reproduzíveis; não é avaliação profissional validada."""
import os, json, tempfile, threading
from pathlib import Path
import numpy as np
import joblib
from sklearn.linear_model import LogisticRegression
from sklearn.pipeline import make_pipeline
from sklearn.preprocessing import StandardScaler
from sklearn.model_selection import train_test_split
from sklearn.metrics import accuracy_score, f1_score, confusion_matrix
DATA=Path(os.getenv("ML_DATA_DIR","/data"))
LABELS=["iniciante","intermediario","avancado"]
_lock=threading.Lock()
_cached=None
_stamp=None

def train(seed=42):
 rng=np.random.default_rng(seed)
 x=np.column_stack([rng.uniform(0,120,1800),rng.integers(0,30,1800),rng.uniform(0,10,1800),rng.uniform(0,40,1800)])
 score=.35*x[:,0]/120+.25*x[:,1]/30+.25*x[:,2]/10+.15*x[:,3]/40
 y=np.digitize(score,[.38,.62])
 a,b,c,d=train_test_split(x,y,test_size=.25,random_state=seed,stratify=y)
 model=make_pipeline(StandardScaler(),LogisticRegression(max_iter=500,random_state=seed))
 model.fit(a,c);pred=model.predict(b)
 result={"accuracy":float(accuracy_score(d,pred)),"f1_macro":float(f1_score(d,pred,average="macro")),"confusion_matrix":confusion_matrix(d,pred,labels=[0,1,2]).tolist(),"labels":LABELS,"training_rows":len(a),"test_rows":len(b),"seed":seed,"dataset":"sintetico-v1","limitation":"Mede apenas dados sintéticos; não determina competências profissionais reais."}
 DATA.mkdir(parents=True,exist_ok=True)
 fd,tmp=tempfile.mkstemp(dir=DATA,suffix=".joblib");os.close(fd)
 try:joblib.dump({"model":model,"metrics":result},tmp);os.replace(tmp,DATA/'model.joblib')
 finally:
  if Path(tmp).exists():Path(tmp).unlink()
 return result

def predict(values):
 global _cached,_stamp
 p=DATA/'model.joblib'
 if not p.exists():raise FileNotFoundError("Modelo ainda não disponível")
 stamp=p.stat().st_mtime_ns
 with _lock:
  if _cached is None or stamp!=_stamp:_cached=joblib.load(p);_stamp=stamp
  record=_cached
 probs=record['model'].predict_proba(np.asarray([values]))[0]
 idx=int(np.argmax(probs))
 return {"level":LABELS[idx],"probabilities":dict(zip(LABELS,map(float,probs))),"modelSeed":record['metrics']['seed'],"dataset":"sintetico-v1","limitation":record['metrics']['limitation']}
