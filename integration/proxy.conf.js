/**
 * Ordre des entrées : du plus spécifique au plus général (première règle qui matche gagne).
 * Les `context` en fonction évitent les ambiguïtés avec `/api` qui couvre aussi `/api/conversions`.
 */
const PROXY_CONFIG = [
  {
    context: (pathname) => pathname.startsWith('/api/ai-summary'),
    target: 'http://localhost:8089',
    secure: false,
    changeOrigin: true,
    logLevel: 'debug',
    pathRewrite: { '^/api/ai-summary': '/ai-summary' },
    proxyTimeout: 900000,
    timeout: 900000,
  },
  {
    context: (pathname) => pathname.startsWith('/api/ocr'),
    target: 'http://localhost:8087',
    secure: false,
    changeOrigin: true,
    logLevel: 'debug',
    pathRewrite: { '^/api/ocr': '/ocr' },
    proxyTimeout: 900000,
    timeout: 900000,
  },
  {
    context: (pathname) => pathname.startsWith('/api/storage'),
    target: 'http://localhost:8088',
    secure: false,
    changeOrigin: true,
    logLevel: 'debug',
    pathRewrite: { '^/api/storage': '/storage' },
    proxyTimeout: 900000,
    timeout: 900000,
  },
  {
    context: (pathname) => pathname.startsWith('/api/conversions'),
    target: 'http://localhost:8086',
    secure: false,
    changeOrigin: true,
    logLevel: 'debug',
    pathRewrite: { '^/api/conversions': '/conversions' },
    // LibreOffice (PDF→DOCX / PDF→XLSX en 2 passes) peut dépasser 5–10 min sur gros fichiers
    proxyTimeout: 900000,
    timeout: 900000,
  },
  {
    // Auth direct → auth-service (8081), plus fiable que la gateway quand elle est lente/bloquée
    context: (pathname) => pathname.startsWith('/api/auth'),
    target: 'http://localhost:8081',
    secure: false,
    changeOrigin: true,
    logLevel: 'debug',
    pathRewrite: { '^/api/auth': '/auth' },
    proxyTimeout: 60000,
    timeout: 60000,
  },
  {
    context: (pathname) => pathname.startsWith('/api'),
    target: 'http://localhost:8080',
    secure: false,
    changeOrigin: true,
    logLevel: 'debug',
    proxyTimeout: 900000,
    timeout: 900000,
  },
];

module.exports = PROXY_CONFIG;
