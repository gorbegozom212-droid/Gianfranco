# Análisis de fotografías con IA – Quality Report App

Este Worker mantiene la clave de OpenAI fuera del APK y recibe una fotografía en formato data URL. Devuelve una propuesta de descripción visual en español para que el inspector la revise y edite antes de insertarla en el reporte.

## Requisitos
- Cuenta de Cloudflare con Workers habilitado.
- Clave de API de OpenAI con facturación/crédito configurado.
- Node.js y Wrangler.

## Despliegue
Desde esta carpeta (`ai-worker`):

```bash
npm install -g wrangler
wrangler login
wrangler secret put OPENAI_API_KEY
wrangler deploy
```

Cuando `wrangler secret put` lo solicite, pega la clave de API de OpenAI. No la agregues al repositorio, al APK ni a archivos de configuración.

Al terminar, Wrangler mostrará una URL parecida a `https://quality-report-ai.<tu-cuenta>.workers.dev`.

## Conectar la aplicación
En `app/src/main/assets/index.html`, asigna esa URL a `AI_ANALYSIS_ENDPOINT` (sin añadir rutas) y genera una nueva APK.

## Seguridad y uso
- La clave de OpenAI solo existe como secreto del Worker.
- El Worker limita el tamaño de imagen a 8 MB y solo acepta JPG, PNG y WEBP.
- Configura una regla de rate limiting en Cloudflare para la ruta del Worker y revisa consumo/costos de OpenAI; el endpoint recibe imágenes desde la aplicación.
- El análisis es una ayuda de redacción visual, no una inspección aprobada ni una determinación de aeronavegabilidad. No genera límites ni referencias AMM/SRM/IPC.
- El usuario debe verificar la imagen y editar la propuesta antes de guardar el reporte.
