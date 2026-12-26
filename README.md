# Finia

App Android (Jetpack Compose, Hilt, Firebase).

## Flujo de ramas y ambientes (dev / qa / producción)

No hay Jira: el nombre de la rama es el identificador de la tarea.

```
FINIA-002 ──PR──▶ integration ──▶ DEV         Finia DEV  (com.devmastercrack.finia.dev)
                      │
                      PR integration → qa
                      ▼
                     qa        ──▶ QA          Finia QA   (com.devmastercrack.finia.qa)
                      │
                      PR qa → main  (= aprobación para producción)
                      ▼
                     main      ──▶ PRODUCCIÓN  Finia      (com.devmastercrack.finia) + GitHub Release con APK y AAB
```

- **Features**: rama `FINIA-###` (solo el número) creada desde `integration`. Numerar en orden: `FINIA-001`, `FINIA-002`…
- **Hotfix**: rama `hotfix/FINIA-###` desde `main`, PR directo a `main` y después regresar el cambio a `qa` e `integration`.
- Merges siempre como merge commit (sin squash ni rebase).
- **`ci.yml`** corre en cada PR hacia `integration`, `qa` o `main`: valida que el origen respete el flujo y corre tests + compilación.
- **`deploy.yml`** corre en cada push a `integration`, `qa` o `main` (ignora cambios solo de `.md`; también se lanza a mano desde Actions): tests, compila el flavor del ambiente, sube a Firebase App Distribution y, en producción, crea un GitHub Release `v<versionName>-b<run>` con APK y AAB.
- Los tres flavors (`dev`, `qa`, `prod` en `app/build.gradle.kts`) tienen applicationId distinto, así que las tres apps conviven en el mismo celular. `dev` y `qa` se compilan como debug; `prod` como release.
- `versionCode` = número de ejecución de Actions (`FINIA_VERSION_CODE`); `versionName` sale de `defaultConfig` (+ `-dev` / `-qa`). Subir `versionName` antes de promover a producción.

### Configuración en GitHub y Firebase

Proyecto de Firebase: `finia-db203`. `app/google-services.json` trae las tres apps.

| Ambiente (GitHub environment) | Rama permitida | Secretos propios | Firebase App |
|---|---|---|---|
| `dev` | `integration` | `FIREBASE_APP_ID` = `1:906308512787:android:7769410be99022d44923e6` | `com.devmastercrack.finia.dev` |
| `qa` | `qa` | `FIREBASE_APP_ID` = `1:906308512787:android:7bc015a3bc2c2aae4923e6` | `com.devmastercrack.finia.qa` |
| `produccion` | `main` | `FIREBASE_APP_ID` = `1:906308512787:android:1d59f1844ec386274923e6` + `FINIA_KEYSTORE_*` (llave de **release**) | `com.devmastercrack.finia` |

- Secretos a nivel repo (los usan dev y qa): `FINIA_KEYSTORE_BASE64`, `FINIA_KEYSTORE_PASSWORD`, `FINIA_KEY_ALIAS`, `FINIA_KEY_PASSWORD` (llave de **pruebas**) y `FIREBASE_SERVICE_ACCOUNT` (cuenta de servicio con rol *Firebase App Distribution Admin* en `finia-db203`).
- Variable opcional por ambiente `FIREBASE_GROUPS` (por defecto `testers`).
- Copias locales de las llaves fuera del repo, en `C:\Users\atarn\.finia\`. **La llave de release no se puede recuperar si se pierde**: respaldarla.
- Un APK compilado en local está firmado con otra llave: Android no lo instala encima de uno de App Tester (desinstalar primero).

## Sesión y datos del usuario

- Registro e inicio de sesión **solo con Google** (Firebase Auth + Credential Manager). No hay correo/contraseña. Sin sesión solo se ve la pantalla de acceso (`SessionGate`).
- Los datos viven en Firestore bajo `users/{uid}`: `accounts` (incluye tarjetas, saldos, límites, corte y pago), `transactions` (ingresos, gastos y transferencias), `categories` y las preferencias de avisos en el propio documento. El `uid` es el mismo para la misma cuenta de Google en cualquier teléfono o reinstalación.
- Caché persistente de Firestore sin tope (`FirebaseModule`): funciona sin conexión, los cambios pendientes sobreviven a cerrar o actualizar la app y se suben al volver la conexión.
- Solo se queda en el teléfono el registro automático (`CaptureStore`): interruptores de lectura de avisos/SMS y detecciones aún sin revisar. Al aceptarlas se vuelven movimientos y se guardan en Firestore.
- `firestore.rules` solo deja a cada usuario leer y escribir lo suyo y no deja borrar el documento del usuario. No se publican solas: `firebase deploy --only firestore:rules --project finia-db203` (con la cuenta que tiene acceso al proyecto).

### Dónde quedan los datos y cómo no perderlos

- **dev, qa y producción usan el mismo proyecto de Firebase (`finia-db203`) y la misma base `(default)`**: entrando con la misma cuenta de Google, Finia DEV, Finia QA y Finia ven y modifican los mismos datos reales. Probar algo destructivo en DEV afecta los datos reales; para eso usar los emuladores (abajo).
- Actualizar o reinstalar la app no borra nada: los datos están en la nube, no en el teléfono.
- **Versión del esquema**: cada documento lleva `esquema` (`ESQUEMA_VERSION` en `FinanceMappers.kt`) y el documento del usuario la última con la que entró. Agregar campos: opcionales al leer, sin subir versión. Renombrar/cambiar tipo o significado: subir la versión y seguir leyendo la forma anterior; nunca borrar campos viejos sin copiarlos antes.
- Respaldo recomendado: activar en Firebase Console > Firestore > *Disaster recovery* los respaldos programados (diarios) y/o la recuperación a un punto en el tiempo (PITR, 7 días).

### Acceso con Google: configuración

- Huellas SHA-1 registradas en Firebase: llave debug local y llave de pruebas (`finia-tester.jks`) en las apps `.dev` y `.qa`; llave de release (`finia-release.jks`) y debug en la de producción. Si se publica en Google Play con *Play App Signing*, agregar también la SHA-1 de la llave de firma de Play.
- Google tiene que estar activado en Firebase Console > Authentication > Sign-in method. Después, regenerar `app/google-services.json` (trae el cliente web `default_web_client_id`) y subirlo: `node scripts/actualizar-google-services.mjs --account <cuenta con acceso>`. Sin ese cliente la pantalla de acceso avisa que Google aún no está activado.

Para probar sin tocar el proyecto real (requiere Java 21 y el emulador de Android):

```
firebase emulators:start --only auth,firestore --project finia-db203
./gradlew installDevDebug -PfirebaseEmulator=true
```
