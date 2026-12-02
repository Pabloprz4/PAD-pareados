import { execFileSync } from "node:child_process";
import { mkdirSync, readFileSync, readdirSync, renameSync, rmSync } from "node:fs";
import { resolve } from "node:path";
import { fileURLToPath } from "node:url";

const compartido = fileURLToPath(new URL("../../shared/src/commonMain/", import.meta.url));
const recursos = resolve(compartido, "composeResources/drawable");
const ficha = resolve(compartido, "kotlin/com/example/ars/features/escaner/presentation/ui/ObraCard.kt");
const directorio = fileURLToPath(new URL("./build/referencias", import.meta.url));
const temporal = `${directorio}-${process.pid}`;

// Usa los mismos pares de IDs e imágenes que la ficha de obra de Kotlin.
const patron = /^\s*"(obra_[a-z0-9_]+)"\s*->\s*Res\.drawable\.(obra_[a-z0-9_]+)\s*$/gm;
const obras = Array.from(readFileSync(ficha, "utf8").matchAll(patron));
if (obras.length === 0) {
  throw new Error("No se encontraron imágenes de obras en ObraCard.kt");
}
const archivos = readdirSync(recursos);

mkdirSync(temporal, { recursive: true });
try {
  for (const [, obraId, recurso] of obras) {
    const coincidencias = archivos.filter((archivo) => archivo.startsWith(`${recurso}.`));
    if (coincidencias.length !== 1) {
      throw new Error(`Se esperaba una imagen para ${obraId} (${recurso})`);
    }
    const original = resolve(recursos, coincidencias[0]);
    const destino = resolve(temporal, `${obraId}.jpg`);
    if (process.platform === "darwin") {
      execFileSync("sips", ["-Z", "500", "-s", "format", "jpeg",
        "-s", "formatOptions", "normal", original, "--out", destino], { stdio: "ignore" });
    } else {
      execFileSync("magick", [original, "-auto-orient", "-resize", "500x500>",
        "-strip", "-quality", "75", destino], { stdio: "ignore" });
    }
  }
  // El directorio pertenece al proceso de preparación y no se versiona.
  rmSync(directorio, { recursive: true, force: true });
  renameSync(temporal, directorio);
  console.log(`Preparadas ${obras.length} referencias en build/referencias.`);
} finally {
  rmSync(temporal, { recursive: true, force: true });
}
