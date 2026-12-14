import axios from 'axios';
import { appConfig } from '../config/appConfig';
import keycloak from '../auth/keycloak';

const api = axios.create({
  baseURL: appConfig.apiUrl,
  timeout: 12000,
  headers: {
    'Content-Type': 'application/json',
  },
});

api.interceptors.request.use(
  async (config) => {
    if (keycloak?.authenticated) {
      try {
        await keycloak.updateToken(30);
      } catch {
        // Laisse le serveur renvoyer 401 si le refresh échoue
      }
      if (keycloak.token) {
        config.headers.Authorization = `Bearer ${keycloak.token}`;
      }
      const parsed = keycloak.tokenParsed;
      if (parsed) {
        const roles = (parsed.realm_access?.roles || []).map((r) => r.toUpperCase());
        const planningRole =
          roles.includes('ADMIN') || roles.includes('ORGANISATEUR')
            ? 'ADMIN'
            : 'ORGANISATEUR';
        config.headers['X-User-Id'] = parsed.preferred_username || 'organisateur';
        config.headers['X-User-Role'] = planningRole;
      }
    }
    return config;
  },
  (error) => Promise.reject(error)
);

export function formatErrorMessage(error, fallback = 'Une erreur est survenue. Veuillez réessayer.') {
  if (!error) return fallback;
  const serverMsg =
    error.response?.data?.message ||
    error.response?.data?.detail ||
    error.response?.data?.error;
  if (typeof serverMsg === 'string' && serverMsg.trim().length > 0 && serverMsg.length < 220) {
    return serverMsg;
  }
  const status = error.response?.status;
  if (status === 401) return 'Votre session a expiré. Veuillez vous reconnecter.';
  if (status === 403) return 'Vous ne disposez pas des droits nécessaires pour cette action.';
  if (status === 404) return 'Élément introuvable ou indisponible pour le moment.';
  if (status === 409) return 'Cette opération entre en conflit avec un élément existant.';
  if (status === 503 || status === 502 || !error.response) {
    return 'Ce module est temporairement indisponible. Réessayez dans quelques instants.';
  }
  return fallback;
}

export default api;
