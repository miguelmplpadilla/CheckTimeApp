/**
 * Proyecto real de Firebase (check-time-5b38f). Datos de la app web registrada en
 * Consola de Firebase > Configuracion del proyecto > Tus apps. No son secretos: el acceso lo controla
 * Firebase Authentication y la base de datos solo la usa el backend.
 */
export const environment = {
  firebase: {
    apiKey: 'AIzaSyD1R6qgH8hUtNnCLzvcmdgD0QCb8fuaKNk',
    authDomain: 'check-time-5b38f.firebaseapp.com',
    projectId: 'check-time-5b38f',
    appId: '1:1059790960758:web:12d54ff4618bf090e5c757',
  },
  /** URL del emulador de Authentication, o null para usar el proyecto real. */
  authEmulatorUrl: null as string | null,
};
