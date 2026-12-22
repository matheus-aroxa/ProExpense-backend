export const config = {
  buildCommand: 'npm run build',
  outputDirectory: 'dist/proexpense/browser',
  routes: [
    { src: '/api/(.*)', dest: '${API_URL}/api/$1', env: ['API_URL'] },
    { handle: 'filesystem' },
    { src: '/(.*)', dest: '/index.html' },
  ],
};
