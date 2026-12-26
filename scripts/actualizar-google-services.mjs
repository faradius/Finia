// Vuelve a bajar app/google-services.json desde Firebase con las tres apps (prod, dev y qa).
// Correrlo después de activar o cambiar proveedores de acceso (p. ej. Google) o huellas SHA:
// así entra el cliente OAuth (default_web_client_id) que necesita "Continuar con Google".
//
//   node scripts/actualizar-google-services.mjs [--account correo-con-acceso@gmail.com]
import { execFileSync } from "node:child_process";
import { mkdtempSync, readFileSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";

const PROYECTO = "finia-db203";
const APPS = [
  "1:906308512787:android:1d59f1844ec386274923e6", // com.devmastercrack.finia
  "1:906308512787:android:7769410be99022d44923e6", // com.devmastercrack.finia.dev
  "1:906308512787:android:7bc015a3bc2c2aae4923e6", // com.devmastercrack.finia.qa
];

const i = process.argv.indexOf("--account");
const cuenta = i > 0 ? ["--account", process.argv[i + 1]] : [];
const dir = mkdtempSync(join(tmpdir(), "zafira-google-services-"));

const configs = APPS.map((app, n) => {
  const salida = join(dir, `${n}.json`);
  execFileSync("firebase", ["apps:sdkconfig", "ANDROID", app, "--project", PROYECTO, "-o", salida, ...cuenta], {
    stdio: "inherit",
    shell: process.platform === "win32",
  });
  return JSON.parse(readFileSync(salida, "utf8"));
});

const unido = { ...configs[0], client: configs.flatMap((c) => c.client) };
writeFileSync("app/google-services.json", JSON.stringify(unido, null, 2) + "\n");

const conGoogle = unido.client.filter((c) => c.oauth_client?.some((o) => o.client_type === 3)).length;
console.log(`google-services.json actualizado: ${unido.client.length} apps, ${conGoogle} con cliente web de Google.`);
if (conGoogle === 0) console.log("Aún sin cliente web: activa Google en Firebase Console > Authentication > Sign-in method.");
