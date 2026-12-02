# Worker de remezclas de Ars

Gestiona la generación. Ars utiliza la sesión de Supabase para solicitar una remezcla y guarda la imagen cuando el usuario decide conservarla.

## Preparación

Desde `cloudflare/ars-remezclas`, utiliza Node.js 24 LTS o posterior, compatible con la versión de Wrangler instalada.

```sh
node preparar-referencias.mjs
node --test worker.test.mjs
npx wrangler@4.170.0 deploy --dry-run
```

La preparación crea las referencias JPEG de hasta 500 píxeles en `build/referencias` a partir de las imágenes de las fichas. En macOS usa `sips`. En Linux o Windows necesita `magick` de ImageMagick. Vuelve a preparar las referencias si cambia el catálogo. Wrangler sube esas copias como assets del Worker. Solo el Worker puede leerlas a través de su vinculación.

## Activar el guardado

En el proyecto **ARS** de Supabase, aplica una vez la migración
[`20261202125330_remezclas_privadas.sql`](../../supabase/migrations/20261202125330_remezclas_privadas.sql)
desde **SQL Editor** si aún no figura aplicada. Crea la tabla y el bucket privado
`ars-remezclas`, con acceso a los archivos limitado a la cuenta propietaria.

## Publicación

Conserva el plan **Workers Free**. Inicia sesión con Wrangler y comprueba que la cuenta que muestra `whoami` es la que contiene el Worker existente `ars-remezclas`.

```sh
npx wrangler@4.170.0 login
npx wrangler@4.170.0 whoami
npx wrangler@4.170.0 deploy
```

Selecciona esa cuenta si Wrangler ofrece varias. La configuración incluye las vinculaciones de Workers AI, referencias y límite de frecuencia. Las variables de Supabase son la URL y la clave **publicable** que ya usa Ars. Si apuntas a otro proyecto de Supabase, actualiza ambos valores.

Tras publicar, este comando comprueba que el Worker responde a una solicitud sin sesión y sin consumir cuota de IA.

```sh
curl -i 'https://ars-remezclas.pcpowerstation.workers.dev/remezclas' \
  -H 'Content-Type: application/json' \
  -d '{}'
```

Debe responder HTTP 401 y `{"codigo":"sesion_requerida"}`. Para probar la generación real, inicia sesión en Ars, abre una obra, pide un cambio y guarda el resultado.

## Peticiones y cuota

`POST /remezclas` acepta `{"obraId":"obra_001","instruccion":"Pon el cuadro en una nave"}` y la cabecera `Authorization: Bearer <token de acceso de Supabase>`. Devuelve la imagen de FLUX.2 Klein 4B a 512 × 512 con su tipo MIME. Los errores devuelven un objeto JSON con `codigo`.

El Worker admite tres generaciones por minuto por cuenta y ubicación de Cloudflare. El límite diario de Workers AI se aplica a toda la cuenta de Cloudflare. Las instrucciones se envían al modelo en el idioma en que escribe el usuario. La API de Supabase recibe el token para validar la sesión. Workers AI recibe la instrucción y la imagen de referencia.
