import { initializeApp, getApps } from 'firebase/app';
import { getAuth, GoogleAuthProvider } from 'firebase/auth';

const firebaseConfig = {
  apiKey: import.meta.env.VITE_FIREBASE_API_KEY || window._env_?.VITE_FIREBASE_API_KEY || '',
  authDomain:
    import.meta.env.VITE_FIREBASE_AUTH_DOMAIN || window._env_?.VITE_FIREBASE_AUTH_DOMAIN || '',
  projectId:
    import.meta.env.VITE_FIREBASE_PROJECT_ID || window._env_?.VITE_FIREBASE_PROJECT_ID || '',
  storageBucket:
    import.meta.env.VITE_FIREBASE_STORAGE_BUCKET ||
    window._env_?.VITE_FIREBASE_STORAGE_BUCKET ||
    '',
  appId: import.meta.env.VITE_FIREBASE_APP_ID || window._env_?.VITE_FIREBASE_APP_ID || '',
};

export const isFirebaseConfigured = Boolean(
  firebaseConfig.apiKey && firebaseConfig.projectId && firebaseConfig.authDomain,
);

const app = getApps().length > 0 ? getApps()[0] : initializeApp(firebaseConfig);
export const firebaseAuth = getAuth(app);
export const googleProvider = new GoogleAuthProvider();
