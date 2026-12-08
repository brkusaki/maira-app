// Empacotado com esbuild em www/fb.js (npm run fb). Expõe window.FB.
import { initializeApp } from 'firebase/app';
import { initializeAuth, indexedDBLocalPersistence, browserLocalPersistence, signInAnonymously, onAuthStateChanged } from 'firebase/auth';
import { initializeFirestore, persistentLocalCache, persistentSingleTabManager, doc, getDoc, setDoc, updateDoc, collection, query, where, onSnapshot, getDocs, writeBatch, serverTimestamp, arrayUnion, Timestamp } from 'firebase/firestore';

const config = {
  apiKey: 'AIzaSyCkCcC8lOBJ7gD5i7eK3q9B11Ne0Yxs8NQ',
  authDomain: 'maira-maya.firebaseapp.com',
  projectId: 'maira-maya',
  storageBucket: 'maira-maya.firebasestorage.app',
  messagingSenderId: '687264900035',
  appId: '1:687264900035:web:f830415227871857e95376',
};
let app, auth, db;
function iniciar() {
  if (app) return { app, auth, db };
  app = initializeApp(config);
  auth = initializeAuth(app, { persistence: [indexedDBLocalPersistence, browserLocalPersistence] });
  try { db = initializeFirestore(app, { localCache: persistentLocalCache({ tabManager: persistentSingleTabManager() }) }); }
  catch { db = initializeFirestore(app, {}); }
  return { app, auth, db };
}
window.FB = { iniciar, signInAnonymously, onAuthStateChanged, doc, getDoc, setDoc, updateDoc, collection, query, where, onSnapshot, getDocs, writeBatch, serverTimestamp, arrayUnion, Timestamp };
