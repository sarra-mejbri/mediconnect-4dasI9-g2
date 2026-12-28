import test from 'node:test';
import assert from 'node:assert/strict';
import { createMailService, supportedEmail } from './mail-service.mjs';

test('accepte les deux domaines demandés', () => {
  assert.equal(supportedEmail('test@gmail.com'), true);
  assert.equal(supportedEmail('test@esprit.tn'), true);
  assert.equal(supportedEmail('test@example.org'), false);
});

test('transmet le message au prestataire simulé', async () => {
  let payload;
  const server = createMailService({
    apiKey: 'test', sender: 'test@example.org',
    send: async (_url, options) => { payload = JSON.parse(options.body); return { ok: true }; },
  });
  await new Promise(resolve => server.listen(0, '127.0.0.1', resolve));
  try {
    const response = await fetch('http://127.0.0.1:' + server.address().port + '/mail-api/send', {
      method: 'POST', headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ to: 'test@esprit.tn', subject: 'Test', text: 'Bonjour' }),
    });
    assert.equal(response.status, 200);
    assert.deepEqual(payload, { from: 'test@example.org', to: ['test@esprit.tn'], subject: 'Test', text: 'Bonjour' });
  } finally { await new Promise(resolve => server.close(resolve)); }
});

test('signale une configuration absente', async () => {
  const server = createMailService();
  await new Promise(resolve => server.listen(0, '127.0.0.1', resolve));
  try {
    const response = await fetch('http://127.0.0.1:' + server.address().port + '/mail-api/status');
    assert.deepEqual(await response.json(), { configured: false, testSender: false });
    const send = await fetch('http://127.0.0.1:' + server.address().port + '/mail-api/send', { method: 'POST' });
    assert.equal(send.status, 503);
  } finally { await new Promise(resolve => server.close(resolve)); }
});
