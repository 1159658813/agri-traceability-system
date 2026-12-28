import { currentUser } from '../api/auth.js';

export function protectedHome(path) {
  return ['/manage', '/farmer'].find(home => path === home || path.startsWith(home + '/')) || null;
}

export function roleHome(role) {
  return role === 'ADMIN' ? '/manage' : role === 'FARMER' ? '/farmer' : null;
}

export function safeReturnPath(redirect, role) {
  const home = roleHome(role);
  if (!home || typeof redirect !== 'string' || !redirect.startsWith('/') ||
      redirect.startsWith('//') || /[\\\u0000-\u0020]/.test(redirect)) return home;
  try {
    const url = new URL(redirect, 'https://local.invalid');
    if (url.origin !== 'https://local.invalid' || protectedHome(url.pathname) !== home ||
        /%2f|%5c/i.test(url.pathname)) return home;
    return url.pathname + url.search + url.hash;
  } catch (_) { return home; }
}

export async function checkManageAccess(to, from, next) {
  const home = protectedHome(to.path);
  if (!home) return next();
  try {
    const account = await currentUser({ notifySession: false });
    const allowed = roleHome(account && account.roleCode);
    if (allowed === home) return next();
    next({ path: allowed || '/login', replace: true });
  } catch (error) {
    next({ path: '/login', query: { redirect: to.fullPath,
        reason: error.status === 401 ? 'session' : 'unavailable' }, replace: true });
  }
}
