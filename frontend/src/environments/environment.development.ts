/** Desarrollo en local: emulador de Firebase Authentication (lo arranca start.sh). */
export const environment = {
  firebase: {
    apiKey: 'demo-api-key',
    authDomain: 'demo-checktime.firebaseapp.com',
    projectId: 'demo-checktime',
    appId: 'demo-app-id',
  },
  authEmulatorUrl: 'http://127.0.0.1:9099' as string | null,
};
