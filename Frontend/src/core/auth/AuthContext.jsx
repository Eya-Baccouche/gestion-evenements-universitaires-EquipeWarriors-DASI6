import React, { createContext, useContext, useEffect, useMemo, useState } from 'react';
import keycloak, { clearTokens, initKeycloak, saveTokens } from './keycloak';

const AuthContext = createContext(null);

const ROLE_LABELS = {
  ADMIN: 'Administrateur',
  ORGANISATEUR: 'Organisateur',
  JURY: 'Jury & Intervenant',
  SPONSOR: 'Partenaire Sponsor',
  ETUDIANT: 'Étudiant',
  PARTICIPANT: 'Étudiant',
};

function numericIdFromSub(sub) {
  if (!sub) return 1;
  let h = 0;
  for (let i = 0; i < sub.length; i += 1) {
    h = (Math.imul(31, h) + sub.charCodeAt(i)) | 0;
  }
  const positive = h & 0x7fffffff;
  return positive === 0 ? 1 : positive;
}

function extractUser(kc) {
  if (!kc?.authenticated || !kc.tokenParsed) return null;
  const parsed = kc.tokenParsed;
  const rawRoles = parsed.realm_access?.roles || [];
  const appRoles = rawRoles
    .map((r) => r.toUpperCase())
    .filter((r) => Object.keys(ROLE_LABELS).includes(r));

  const rolePriority = ['ADMIN', 'ORGANISATEUR', 'JURY', 'SPONSOR', 'ETUDIANT', 'PARTICIPANT'];
  const primaryRole =
    rolePriority.find((r) => appRoles.includes(r)) ||
    'ETUDIANT';

  const fullName =
    parsed.name ||
    [parsed.given_name, parsed.family_name].filter(Boolean).join(' ') ||
    parsed.preferred_username ||
    'Membre ESPRIT';

  const parsedNumericId = Number(parsed.user_id);
  const numericId =
    Number.isFinite(parsedNumericId) && parsedNumericId > 0
      ? parsedNumericId
      : numericIdFromSub(parsed.sub);

  return {
    id: numericId,
    sub: parsed.sub || '',
    username: parsed.preferred_username || 'membre',
    email: parsed.email || '',
    name: fullName,
    initials: fullName
      .split(' ')
      .map((part) => part[0])
      .join('')
      .slice(0, 2)
      .toUpperCase(),
    roles: appRoles.length ? appRoles : ['ETUDIANT'],
    primaryRole,
    roleLabel: ROLE_LABELS[primaryRole] || 'Membre Campus',
  };
}

export function AuthProvider({ children }) {
  const [initialized, setInitialized] = useState(false);
  const [authenticated, setAuthenticated] = useState(false);
  const [user, setUser] = useState(null);
  const [authError, setAuthError] = useState(null);

  useEffect(() => {
    let active = true;

    initKeycloak()
      .then((auth) => {
        if (!active) return;
        setAuthenticated(Boolean(auth));
        setUser(auth ? extractUser(keycloak) : null);
        setAuthError(null);
      })
      .catch(() => {
        if (!active) return;
        setAuthenticated(false);
        setUser(null);
        setAuthError('Le portail d’authentification est momentanément indisponible.');
      })
      .finally(() => {
        if (active) setInitialized(true);
      });

    keycloak.onTokenExpired = () => {
      keycloak
        .updateToken(30)
        .then(() => saveTokens(keycloak))
        .catch(() => {
          clearTokens();
          if (active) {
            setAuthenticated(false);
            setUser(null);
          }
        });
    };

    return () => {
      active = false;
    };
  }, []);

  const value = useMemo(() => {
    const roles = user?.roles || [];
    const hasRole = (...expected) =>
      expected.some((role) => roles.includes(role.toUpperCase()));

    return {
      initialized,
      authenticated,
      user,
      authError,
      hasRole,
      isAdmin: hasRole('ADMIN'),
      isOrganizer: hasRole('ADMIN', 'ORGANISATEUR'),
      isJury: hasRole('ADMIN', 'ORGANISATEUR', 'JURY'),
      isSponsor: hasRole('ADMIN', 'ORGANISATEUR', 'SPONSOR'),
      isStudent: hasRole('ETUDIANT', 'PARTICIPANT'),
      login: () =>
        keycloak.login({
          redirectUri: window.location.origin + window.location.pathname,
        }),
      register: () =>
        keycloak.register({
          redirectUri: window.location.origin + window.location.pathname,
        }),
      logout: () => {
        clearTokens();
        return keycloak.logout({
          redirectUri: window.location.origin,
        });
      },
      accountManagement: () => keycloak.accountManagement(),
    };
  }, [initialized, authenticated, user, authError]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth doit être utilisé dans AuthProvider');
  return ctx;
}
