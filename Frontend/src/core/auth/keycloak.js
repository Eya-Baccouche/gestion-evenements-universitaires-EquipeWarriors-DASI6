import Keycloak from 'keycloak-js';
import { appConfig } from '../config/appConfig';

// Polyfill RFC 4122 UUIDv4 pour les contextes HTTP publics (ex. Azure sans HTTPS)
// ou crypto.randomUUID est desactive par le navigateur alors que crypto.getRandomValues reste disponible.
if (
  typeof window !== 'undefined' &&
  window.crypto &&
  typeof window.crypto.randomUUID !== 'function' &&
  typeof window.crypto.getRandomValues === 'function'
) {
  window.crypto.randomUUID = () => {
    const bytes = new Uint8Array(16);
    window.crypto.getRandomValues(bytes);
    bytes[6] = (bytes[6] & 0x0f) | 0x40;
    bytes[8] = (bytes[8] & 0x3f) | 0x80;
    const hex = Array.from(bytes, (b) => b.toString(16).padStart(2, '0')).join('');
    return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`;
  };
}

const STORAGE_KEY = 'esprit-campus-auth';

const keycloak = new Keycloak({
  url: appConfig.keycloakUrl,
  realm: appConfig.keycloakRealm,
  clientId: appConfig.keycloakClientId,
});

export function saveTokens(kc) {
  try {
    if (kc?.token && kc?.refreshToken) {
      window.sessionStorage.setItem(
        STORAGE_KEY,
        JSON.stringify({
          token: kc.token,
          refreshToken: kc.refreshToken,
          idToken: kc.idToken,
        })
      );
    }
  } catch {
    // Ignore si sessionStorage est indisponible
  }
}

export function clearTokens() {
  try {
    window.sessionStorage.removeItem(STORAGE_KEY);
  } catch {
    // Ignore
  }
}

function loadSavedTokens() {
  try {
    const raw = window.sessionStorage.getItem(STORAGE_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

let initPromise = null;

const supportsWebCrypto =
  typeof window !== 'undefined' && Boolean(window.crypto?.subtle);

export function initKeycloak() {
  if (!initPromise) {
    const hasOAuthCallback =
      window.location.search.includes('code=') ||
      window.location.hash.includes('code=');
    const saved = hasOAuthCallback ? null : loadSavedTokens();

    const options = {
      pkceMethod: supportsWebCrypto ? 'S256' : false,
      checkLoginIframe: false,
    };

    if (saved?.token && saved?.refreshToken) {
      options.token = saved.token;
      options.refreshToken = saved.refreshToken;
      if (saved.idToken) options.idToken = saved.idToken;
    }

    keycloak.onAuthSuccess = () => saveTokens(keycloak);
    keycloak.onAuthRefreshSuccess = () => saveTokens(keycloak);
    keycloak.onAuthLogout = () => clearTokens();
    keycloak.onAuthRefreshError = () => clearTokens();

    initPromise = keycloak
      .init(options)
      .then(async (authenticated) => {
        if (authenticated) {
          try {
            await keycloak.updateToken(30);
            saveTokens(keycloak);
            return true;
          } catch {
            clearTokens();
            return false;
          }
        }
        if (saved) clearTokens();
        return false;
      })
      .catch((err) => {
        if (saved) {
          // Si le jeton sauvegardé est invalide/expiré, on réinitialise proprement
          clearTokens();
          initPromise = null;
          return keycloak.init({
            pkceMethod: supportsWebCrypto ? 'S256' : false,
            checkLoginIframe: false,
          });
        }
        throw err;
      });
  }
  return initPromise;
}

export default keycloak;
