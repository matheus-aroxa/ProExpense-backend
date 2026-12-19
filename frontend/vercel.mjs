const apiUrl = process.env.API_URL?.replace(/\/+$/, '');
if (!apiUrl) throw new Error('API_URL is not set. Add it to the Vercel project environment variables.');

export const config = {
  buildCommand: 'npm run build',
  outputDirectory: 'dist/proexpense/browser',
  rewrites: [
    { source: '/api/:path*', destination: `${apiUrl}/api/:path*` },
    { source: '/((?!api/).*)', destination: '/index.html' },
  ],
};
