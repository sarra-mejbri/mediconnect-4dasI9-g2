import { spawn } from 'node:child_process';
import { existsSync } from 'node:fs';
import { mkdtemp, rm, writeFile } from 'node:fs/promises';
import { createServer } from 'node:net';
import { resolve, join } from 'node:path';
import { tmpdir } from 'node:os';
import { createMailService } from './mail-service.mjs';

const envFile = resolve('.env.mail.local');
if (existsSync(envFile)) process.loadEnvFile(envFile);

function availablePort(preferred) {
  return new Promise((resolvePort, reject) => {
    const probe = createServer();
    probe.once('error', error => {
      if (error.code === 'EADDRINUSE') {
        reject(new Error(`Le port ${preferred} est déjà utilisé. Ferme l’ancienne instance Angular puis relance MediConnect sur ce port.`));
        return;
      }
      reject(error);
    });
    probe.once('listening', () => {
      const address = probe.address();
      if (!address || typeof address === 'string') {
        probe.close();
        reject(new Error('Port local introuvable.'));
        return;
      }
      probe.close(error => error ? reject(error) : resolvePort(address.port));
    });
    probe.listen(preferred, '127.0.0.1');
  });
}

const mail = createMailService({ apiKey: process.env.RESEND_API_KEY, sender: process.env.MAIL_FROM });
await new Promise((resolveListen, rejectListen) => {
  mail.once('error', rejectListen);
  mail.listen(0, '127.0.0.1', resolveListen);
});
const mailPort = mail.address().port;
const requestedPortIndex = process.argv.indexOf('--port');
const requestedPort = requestedPortIndex >= 0 ? Number(process.argv[requestedPortIndex + 1]) : 4303;
const frontendPort = await availablePort(Number.isInteger(requestedPort) && requestedPort > 0 ? requestedPort : 4303);
const ms3Target = process.env.MS3_API_URL || 'http://127.0.0.1:8083';
const proxyFolder = await mkdtemp(join(tmpdir(), 'mediconnect-proxy-'));
const proxyPath = join(proxyFolder, 'proxy.json');
await writeFile(proxyPath, JSON.stringify({
  '/mail-api/**': { target: 'http://127.0.0.1:' + mailPort, changeOrigin: true },
  '/api': { target: ms3Target, changeOrigin: true },
  '/api/**': { target: ms3Target, changeOrigin: true },
}));

const cliArguments = process.argv.slice(2).filter((value, index, args) =>
  value !== '--port' && (index === 0 || args[index - 1] !== '--port'));
const angular = spawn(process.execPath, [
  resolve('node_modules/@angular/cli/bin/ng.js'), 'serve', ...cliArguments,
  '--port', String(frontendPort), '--proxy-config', proxyPath,
], { stdio: 'inherit' });
let closing = false;
async function cleanup() {
  if (closing) return;
  closing = true;
  if (mail.listening) await new Promise(resolveClose => mail.close(() => resolveClose()));
  await rm(proxyFolder, { recursive: true, force: true });
}
angular.on('error', async error => {
  console.error('Impossible de lancer Angular :', error.message);
  await cleanup();
  process.exitCode = 1;
});
angular.on('exit', async code => {
  await cleanup();
  process.exitCode = code ?? 1;
});
for (const signal of ['SIGINT', 'SIGTERM']) {
  process.on(signal, () => { angular.kill(signal); void cleanup(); });
}
