import { existsSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

// Variables already set in the shell take precedence over the repository's .env file.
const envFile = fileURLToPath(new URL('../.env', import.meta.url));
if (existsSync(envFile)) process.loadEnvFile(envFile);

const target = process.env.API_URL || 'http://localhost:8090';

export default {
  '/api': { target, secure: target.startsWith('https:'), changeOrigin: true, logLevel: 'warn' },
};
