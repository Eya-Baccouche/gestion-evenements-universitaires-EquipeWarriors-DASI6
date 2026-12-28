const runtime = typeof window !== 'undefined' ? window.__APP_CONFIG__ || {} : {};
const host =
  typeof window !== 'undefined' && window.location?.hostname
    ? window.location.hostname
    : 'localhost';
const protocol =
  typeof window !== 'undefined' && window.location?.protocol === 'https:'
    ? 'https:'
    : 'http:';

const isHttps = protocol === 'https:';

export const appConfig = {
  apiUrl:
    runtime.API_URL ||
    import.meta.env.VITE_API_URL ||
    (isHttps ? `${protocol}//${host}/api-gw` : `${protocol}//${host}:8090`),
  keycloakUrl:
    runtime.KEYCLOAK_URL ||
    import.meta.env.VITE_KEYCLOAK_URL ||
    (isHttps ? `${protocol}//${host}/auth` : `${protocol}//${host}:9090`),
  keycloakRealm:
    runtime.KEYCLOAK_REALM || import.meta.env.VITE_KEYCLOAK_REALM || 'events',
  keycloakClientId:
    runtime.KEYCLOAK_CLIENT_ID ||
    import.meta.env.VITE_KEYCLOAK_CLIENT_ID ||
    'frontend',
};
