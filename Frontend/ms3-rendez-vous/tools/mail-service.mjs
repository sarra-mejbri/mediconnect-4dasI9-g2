import { createServer } from 'node:http';

export function supportedEmail(value) {
  return typeof value === 'string' && value.trim().length <= 254 &&
    /^[^\s@]+@(gmail\.com|esprit\.tn)$/i.test(value.trim());
}

export function createMailService({ apiKey, sender, send = fetch } = {}) {
  const configured = Boolean(apiKey && sender);
  function reply(res, status, body) {
    res.writeHead(status, { 'Content-Type': 'application/json; charset=utf-8', 'Cache-Control': 'no-store' });
    res.end(JSON.stringify(body));
  }
  return createServer(async (req, res) => {
    if (req.method === 'GET' && req.url === '/mail-api/status') {
      return reply(res, 200, { configured, testSender: sender?.endsWith('@resend.dev') ?? false });
    }
    if (req.method !== 'POST' || req.url !== '/mail-api/send') {
      return reply(res, 404, { error: 'Route introuvable.' });
    }
    if (!configured) return reply(res, 503, { error: 'Le service e-mail doit être configuré.' });
    if (!req.headers['content-type']?.startsWith('application/json')) {
      return reply(res, 415, { error: 'Format JSON requis.' });
    }
    try {
      let body = '';
      for await (const chunk of req) {
        body += chunk.toString();
        if (body.length > 16000) return reply(res, 413, { error: 'Message trop long.' });
      }
      const { to, subject, text } = JSON.parse(body);
      if (!supportedEmail(to) || typeof subject !== 'string' || !subject.trim() || subject.length > 160 ||
          typeof text !== 'string' || !text.trim() || text.length > 5000) {
        return reply(res, 400, { error: 'Vérifiez le destinataire, l’objet et le message.' });
      }
      const result = await send('https://api.resend.com/emails', {
        method: 'POST',
        headers: { Authorization: 'Bearer ' + apiKey, 'Content-Type': 'application/json' },
        body: JSON.stringify({ from: sender, to: [to.trim()], subject: subject.trim(), text: text.trim() }),
        signal: AbortSignal.timeout(15000),
      });
      if (!result.ok) return reply(res, 502, { error: 'Le prestataire a refusé l’envoi. Vérifiez la configuration et le destinataire.' });
      return reply(res, 200, { accepted: true });
    } catch (error) {
      if (error instanceof SyntaxError) return reply(res, 400, { error: 'JSON invalide.' });
      return reply(res, 502, { error: 'Le service e-mail est indisponible. Vérifiez avant de réessayer.' });
    }
  });
}
