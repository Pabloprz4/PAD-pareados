const modelo = "@cf/black-forest-labs/flux-2-klein-4b";
const maximoInstruccion = 300;
const maximoSolicitud = 4096;
const maximoImagen = 2 * 1024 * 1024;
const cabeceras = {
  "Access-Control-Allow-Origin": "*",
  "Cache-Control": "no-store",
};

export default {
  async fetch(solicitud, entorno) {
    const url = new URL(solicitud.url);
    if (url.pathname !== "/remezclas") {
      return responderError(404, "solicitud_invalida");
    }
    if (solicitud.method === "OPTIONS") {
      return new Response(null, {
        status: 204,
        headers: {
          ...cabeceras,
          "Access-Control-Allow-Methods": "POST, OPTIONS",
          "Access-Control-Allow-Headers": "Authorization, Content-Type",
          "Access-Control-Max-Age": "600",
        },
      });
    }
    if (solicitud.method !== "POST") {
      return responderError(405, "solicitud_invalida", { Allow: "POST, OPTIONS" });
    }

    const autorizacion = solicitud.headers.get("Authorization");
    if (!autorizacion || autorizacion.length > 8192 || !/^Bearer [^\s]+$/i.test(autorizacion)) {
      return responderError(401, "sesion_requerida");
    }

    const datos = await leerSolicitud(solicitud);
    if (!datos) {
      return responderError(400, "solicitud_invalida");
    }

    try {
      // Supabase verifica el token y devuelve la cuenta a la que pertenece.
      const respuesta = await fetch(`${entorno.SUPABASE_URL}/auth/v1/user`, {
        headers: { Authorization: autorizacion, apikey: entorno.SUPABASE_CLAVE_PUBLICA },
        // Workers permite gestionar la redirección sin reenviar las credenciales.
        redirect: "manual",
        signal: AbortSignal.timeout(6000),
      });
      if ([400, 401, 403].includes(respuesta.status)) {
        return responderError(401, "sesion_requerida");
      }
      if (!respuesta.ok) {
        return responderError(503, "generacion_no_disponible");
      }

      const usuario = await respuesta.json();
      if (typeof usuario.id !== "string" || !usuario.id) {
        return responderError(503, "generacion_no_disponible");
      }
      if (usuario.is_anonymous === true || typeof usuario.email !== "string" || !usuario.email.trim()) {
        return responderError(403, "cuenta_requerida");
      }

      // El identificador solo puede apuntar a una referencia del catálogo.
      const direccion = new URL(`/${datos.obraId}.jpg`, url);
      const referencia = await entorno.REFERENCIAS.fetch(new Request(direccion));
      if (referencia.status === 404) {
        return responderError(404, "obra_no_encontrada");
      }
      if (!referencia.ok) {
        return responderError(503, "generacion_no_disponible");
      }

      const limite = await entorno.LIMITE_REMEZCLAS.limit({ key: usuario.id });
      if (limite.success === false) {
        return responderError(429, "limite_alcanzado", { "Retry-After": "60" });
      }
      if (limite.success !== true) {
        return responderError(503, "generacion_no_disponible");
      }

      return await generarImagen(datos, referencia, entorno.AI);
    } catch {
      return responderError(503, "generacion_no_disponible");
    }
  },
};

async function leerSolicitud(solicitud) {
  const tipo = solicitud.headers.get("Content-Type")?.split(";", 1)[0].trim().toLowerCase();
  if (tipo !== "application/json" || !solicitud.body) {
    return null;
  }

  let leidos = 0;
  const cuerpo = solicitud.body.pipeThrough(new TransformStream({
    transform(parte, controlador) {
      leidos += parte.byteLength;
      if (leidos > maximoSolicitud) {
        controlador.error(new Error("Solicitud demasiado larga"));
      } else {
        controlador.enqueue(parte);
      }
    },
  }));

  const datos = await new Response(cuerpo).json().catch(() => null);
  const { obraId, instruccion } = datos ?? {};
  if (
    typeof obraId !== "string" || !/^obra_[a-z0-9_]{1,60}$/.test(obraId) ||
    typeof instruccion !== "string" || !instruccion.trim() ||
    Array.from(instruccion).length > maximoInstruccion
  ) {
    return null;
  }
  return { obraId, instruccion };
}

async function generarImagen(datos, referencia, ia) {
  const formulario = new FormData();
  formulario.set("input_image_0", await referencia.blob(), `${datos.obraId}.jpg`);
  formulario.set("prompt", datos.instruccion);
  formulario.set("width", "512");
  formulario.set("height", "512");

  // Response prepara el separador del formulario que utiliza Workers AI.
  const carga = new Response(formulario);
  try {
    const resultado = await ia.run(modelo, {
      multipart: {
        body: carga.body,
        contentType: carga.headers.get("Content-Type"),
      },
    });

    const imagen = resultado?.image;
    if (typeof imagen !== "string" || imagen.length > Math.ceil(maximoImagen / 3) * 4) {
      return responderError(502, "generacion_no_disponible");
    }
    const bytes = Uint8Array.fromBase64(imagen);
    const tipo = tipoImagen(bytes);
    if (!tipo || bytes.byteLength > maximoImagen) {
      return responderError(502, "generacion_no_disponible");
    }
    return new Response(bytes, {
      headers: { ...cabeceras, "Content-Type": tipo, "X-Content-Type-Options": "nosniff" },
    });
  } catch (error) {
    // El código de Workers AI distingue la cuota diaria de la saturación puntual.
    if (Number(error?.code) === 3036 || /\b3036\b/.test(error?.message ?? "")) {
      return responderError(429, "limite_alcanzado");
    }
    return responderError(502, "generacion_no_disponible");
  }
}

function tipoImagen(bytes) {
  if ([255, 216, 255].every((valor, indice) => bytes[indice] === valor)) {
    return "image/jpeg";
  }
  if ([137, 80, 78, 71, 13, 10, 26, 10].every((valor, indice) => bytes[indice] === valor)) {
    return "image/png";
  }
  if (
    [82, 73, 70, 70].every((valor, indice) => bytes[indice] === valor) &&
    [87, 69, 66, 80].every((valor, indice) => bytes[indice + 8] === valor)
  ) {
    return "image/webp";
  }
  return null;
}

function responderError(status, codigo, adicionales = {}) {
  return Response.json({ codigo }, { status, headers: { ...cabeceras, ...adicionales } });
}
