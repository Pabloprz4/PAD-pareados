import assert from "node:assert/strict";
import { test } from "node:test";
import worker from "./worker.mjs";

const url = "https://ars-remezclas.example/remezclas";
const token = "Bearer token-de-prueba";
const usuario = { id: "cuenta-a", email: "cuenta@example.test", is_anonymous: false };
const instruccion = "Cámbiale el vestido a la niña por un chándal amarillo.";
const datos = { obraId: "obra_001", instruccion };
const imagen = Uint8Array.of(255, 216, 255, 217);

function solicitud(cuerpo = datos) {
  return new Request(url, {
    method: "POST",
    headers: { Authorization: token, "Content-Type": "application/json" },
    body: JSON.stringify(cuerpo),
  });
}

function preparar(t, {
  cuenta = usuario,
  estadoAuth = 200,
  limite = true,
  errorIa,
} = {}) {
  const llamadas = { auth: 0, referencias: [], limite: [], ia: 0 };
  t.mock.method(globalThis, "fetch", async (direccion, opciones) => {
    llamadas.auth++;
    assert.equal(direccion, "https://ars.example/auth/v1/user");
    assert.equal(opciones.headers.Authorization, token);
    assert.equal(opciones.headers.apikey, "sb_publishable_prueba");
    assert.equal(opciones.redirect, "manual");
    if (estadoAuth === 302) return Response.redirect("https://otro.example/auth");
    return Response.json(cuenta, { status: estadoAuth });
  });

  const entorno = {
    SUPABASE_URL: "https://ars.example",
    SUPABASE_CLAVE_PUBLICA: "sb_publishable_prueba",
    REFERENCIAS: {
      async fetch(peticion) {
        const ruta = new URL(peticion.url).pathname;
        llamadas.referencias.push(ruta);
        assert.equal(peticion.headers.has("Authorization"), false);
        return ruta === "/obra_001.jpg"
          ? new Response(imagen, { headers: { "Content-Type": "image/jpeg" } })
          : new Response(null, { status: 404 });
      },
    },
    LIMITE_REMEZCLAS: {
      async limit({ key }) {
        llamadas.limite.push(key);
        return { success: limite };
      },
    },
    AI: {
      async run(modelo, { multipart }) {
        llamadas.ia++;
        assert.equal(modelo, "@cf/black-forest-labs/flux-2-klein-4b");
        const formulario = await new Response(multipart.body, {
          headers: { "Content-Type": multipart.contentType },
        }).formData();
        assert.equal(formulario.get("prompt"), instruccion);
        assert.equal(formulario.get("width"), "512");
        assert.equal(formulario.get("height"), "512");
        const referencia = formulario.get("input_image_0");
        assert.equal(referencia.name, "obra_001.jpg");
        assert.deepEqual(new Uint8Array(await referencia.arrayBuffer()), imagen);
        if (errorIa) throw errorIa;
        return { image: Buffer.from(imagen).toString("base64") };
      },
    },
  };
  return { entorno, llamadas };
}

async function comprobarError(respuesta, estado, codigo) {
  assert.equal(respuesta.status, estado);
  assert.deepEqual(await respuesta.json(), { codigo });
}

test("permite el preflight web y exige un token en la petición de generación", async (t) => {
  const { entorno, llamadas } = preparar(t);
  const origen = "https://ars.example";
  const preflight = await worker.fetch(new Request(url, {
    method: "OPTIONS",
    headers: { Origin: origen, "Access-Control-Request-Headers": "authorization,content-type" },
  }), entorno);
  assert.equal(preflight.status, 204);
  assert.equal(preflight.headers.get("Access-Control-Allow-Origin"), "*");
  assert.match(preflight.headers.get("Access-Control-Allow-Headers"), /Authorization/i);

  await comprobarError(await worker.fetch(new Request(url, { method: "POST" }), entorno),
    401, "sesion_requerida");
  assert.equal(llamadas.auth, 0);
  assert.equal(llamadas.ia, 0);
});

test("rechaza cuerpos grandes e identificadores inválidos antes de consultar Auth", async (t) => {
  const { entorno, llamadas } = preparar(t);
  for (const cuerpo of [
    { ...datos, obraId: "https://example.test/obra.jpg" },
    { ...datos, instruccion: "ñ".repeat(301) },
    { ...datos, relleno: "x".repeat(5000) },
  ]) {
    await comprobarError(await worker.fetch(solicitud(cuerpo), entorno),
      400, "solicitud_invalida");
  }
  assert.equal(llamadas.auth, 0);
  assert.equal(llamadas.ia, 0);
});

test("valida la sesión con Supabase y rechaza los tokens caducados", async (t) => {
  const { entorno, llamadas } = preparar(t, { estadoAuth: 401 });
  await comprobarError(await worker.fetch(solicitud(), entorno), 401, "sesion_requerida");
  assert.equal(llamadas.auth, 1);
  assert.equal(llamadas.ia, 0);
});

test("una redirección de Supabase no permite generar la imagen", async (t) => {
  const { entorno, llamadas } = preparar(t, { estadoAuth: 302 });
  await comprobarError(await worker.fetch(solicitud(), entorno), 503, "generacion_no_disponible");
  assert.equal(llamadas.auth, 1);
  assert.deepEqual(llamadas.referencias, []);
  assert.equal(llamadas.ia, 0);
});

test("rechaza la sesión anónima aunque incluya un correo", async (t) => {
  const { entorno, llamadas } = preparar(t, { cuenta: { ...usuario, is_anonymous: true } });
  await comprobarError(await worker.fetch(solicitud(), entorno), 403, "cuenta_requerida");
  assert.equal(llamadas.auth, 1);
  assert.equal(llamadas.ia, 0);
});

test("no genera referencias ajenas al catálogo", async (t) => {
  const { entorno, llamadas } = preparar(t);
  await comprobarError(await worker.fetch(solicitud({ ...datos, obraId: "obra_desconocida" }), entorno),
    404, "obra_no_encontrada");
  assert.deepEqual(llamadas.limite, []);
  assert.equal(llamadas.ia, 0);
});

test("limita por cuenta y no llama al modelo si Cloudflare bloquea la petición", async (t) => {
  const { entorno, llamadas } = preparar(t, { limite: false });
  const respuesta = await worker.fetch(solicitud(), entorno);
  assert.equal(respuesta.headers.get("Retry-After"), "60");
  await comprobarError(respuesta, 429, "limite_alcanzado");
  assert.deepEqual(llamadas.limite, [usuario.id]);
  assert.equal(llamadas.ia, 0);
});

test("envía la instrucción y referencia a FLUX una vez y devuelve bytes", async (t) => {
  const { entorno, llamadas } = preparar(t);
  const respuesta = await worker.fetch(solicitud(), entorno);
  assert.equal(respuesta.status, 200);
  assert.equal(respuesta.headers.get("Content-Type"), "image/jpeg");
  assert.equal(respuesta.headers.get("Cache-Control"), "no-store");
  assert.deepEqual(new Uint8Array(await respuesta.arrayBuffer()), imagen);
  assert.deepEqual(llamadas.referencias, ["/obra_001.jpg"]);
  assert.deepEqual(llamadas.limite, [usuario.id]);
  assert.equal(llamadas.ia, 1);
});

test("reconoce el agotamiento de la cuota diaria de Workers AI", async (t) => {
  const { entorno, llamadas } = preparar(t, { errorIa: new Error("AiError: 3036") });
  await comprobarError(await worker.fetch(solicitud(), entorno), 429, "limite_alcanzado");
  assert.equal(llamadas.ia, 1);
});

test("trata la saturación puntual del modelo como un fallo recuperable", async (t) => {
  const { entorno, llamadas } = preparar(t, { errorIa: new Error("AiError: 3040") });
  await comprobarError(await worker.fetch(solicitud(), entorno), 502, "generacion_no_disponible");
  assert.equal(llamadas.ia, 1);
});
