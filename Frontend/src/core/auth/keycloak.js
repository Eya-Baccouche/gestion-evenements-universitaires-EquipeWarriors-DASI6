import Keycloak from 'keycloak-js';
import { appConfig } from '../config/appConfig';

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

export function initKeycloak() {
  if (!initPromise) {
    const hasOAuthCallback =
      window.location.search.includes('code=') ||
      window.location.hash.includes('code=');
    const saved = hasOAuthCallback ? null : loadSavedTokens();

    const options = {
      pkceMethod: 'S256',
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
            pkceMethod: 'S256',
            checkLoginIframe: false,
          });
        }
        throw err;
      });
  }
  return initPromise;
}

export default keycloak;
