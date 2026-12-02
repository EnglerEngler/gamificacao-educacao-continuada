import json
import uuid
from types import SimpleNamespace
from unittest.mock import Mock

import pytest
from fastapi.testclient import TestClient

@pytest.fixture
def client(tmp_path, monkeypatch):
    import model
    import app
    monkeypatch.setattr(model, 'DATA', tmp_path)
    monkeypatch.setattr(app, 'DATA', tmp_path)
    monkeypatch.setattr(model, '_cached', None)
    monkeypatch.setattr(model, '_stamp', None)
    with TestClient(app.app) as client:
        yield client

HEADERS = {'X-Internal-Token': 'af-local-internal-2026'}

def test_modelo_real_e_controle_de_acesso(client):
    assert client.get('/health').json()['modelReady']
    features = {'months': 12, 'courses': 4, 'grade': 8, 'hours': 6}
    assert client.post('/predict', json=features).status_code == 401
    result = client.post('/predict', json=features, headers=HEADERS)
    assert result.status_code == 200
    payload = result.json()
    assert payload['level'] in ('iniciante', 'intermediario', 'avancado')
    assert abs(sum(payload['probabilities'].values()) - 1) < 1e-6
    assert payload['dataset'] == 'sintetico-v1'
    features['grade'] = 11
    assert client.post('/predict', json=features, headers=HEADERS).status_code == 422

def test_busca_retorna_fontes_relevantes(client):
    response = client.post('/retrieve', json={'query':'Java APIs REST Spring'}, headers=HEADERS)
    assert response.status_code == 200
    assert response.json()['documents'][0]['courseId'] == 'java-rest'
    assert client.post('/retrieve', json={'query':'Java'}).status_code == 401

def test_worker_confirma_apos_callback_e_reusa_resultado(tmp_path, monkeypatch):
    import worker
    monkeypatch.setattr(worker, 'DATA', tmp_path)
    calls = []
    monkeypatch.setattr(worker, 'callback', lambda *args: calls.append(args))
    train = Mock(return_value={'accuracy': 0.9})
    monkeypatch.setattr(worker, 'train', train)
    channel = Mock()
    delivery = SimpleNamespace(delivery_tag=1)
    job = str(uuid.uuid4())
    body = json.dumps({'id': job, 'seed': 42}).encode()
    worker.work(channel, delivery, None, body)
    worker.work(channel, delivery, None, body)
    assert train.call_count == 1
    assert channel.basic_ack.call_count == 2
    assert [entry[1] for entry in calls] == ['EXECUTANDO', 'CONCLUIDO', 'CONCLUIDO']
    worker.work(channel, delivery, None, b'{}')
    channel.basic_reject.assert_called_once_with(1, requeue=False)
