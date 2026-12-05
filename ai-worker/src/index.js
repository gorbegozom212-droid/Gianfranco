export default {
  async fetch(request, env) {
    const cors = {
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "POST, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type"
    };
    if (request.method === "OPTIONS") return new Response(null, { headers: cors });
    if (request.method !== "POST") return json({ error: "Método no permitido" }, 405, cors);
    if (!env.OPENAI_API_KEY) return json({ error: "Falta configurar OPENAI_API_KEY en el servidor" }, 500, cors);
    try {
      const body = await request.json();
      const image = body.imageData;
      if (typeof image !== "string" || !/^data:image\/(jpeg|jpg|png|webp);base64,/i.test(image)) {
        return json({ error: "Envía una imagen JPG, PNG o WEBP en formato base64" }, 400, cors);
      }
      if (image.length > 11000000) return json({ error: "La imagen supera el límite de 8 MB" }, 413, cors);
      const response = await fetch("https://api.openai.com/v1/responses", {
        method: "POST",
        headers: { "Authorization": "Bearer " + env.OPENAI_API_KEY, "Content-Type": "application/json" },
        body: JSON.stringify({
          model: "gpt-5.4-mini",
          store: false,
          input: [{
            role: "user",
            content: [
              { type: "input_text", text: "Actúa como asistente de redacción para reportes de inspección visual aeronáutica. Describe en español, con terminología técnica y en un solo párrafo, únicamente lo que sea visible en la fotografía: componente o zona solo si puede identificarse, tipo de condición aparente, ubicación relativa y extensión visible. Distingue observaciones de incertidumbres. No afirmes que existe corrosión, fisura, desgaste o daño si la imagen no lo permite. No inventes medidas, límites, causas, condición de aeronavegabilidad, referencias AMM/SRM/IPC ni acciones correctivas. Si no se puede identificar con certeza, dilo expresamente y solicita inspección física. Devuelve solo la propuesta de descripción, sin encabezados ni conclusiones." },
              { type: "input_image", image_url: image, detail: "high" }
            ]
          }]
        })
      });
      const data = await response.json();
      if (!response.ok) return json({ error: data.error && data.error.message ? data.error.message : "Error al consultar el servicio de IA" }, response.status, cors);
      const text = (data.output || []).flatMap(item => item.content || []).filter(part => part.type === "output_text").map(part => part.text).join("\n").trim();
      if (!text) return json({ error: "La IA no devolvió una descripción" }, 502, cors);
      return json({ description: text }, 200, cors);
    } catch (error) {
      return json({ error: "No se pudo analizar la imagen: " + error.message }, 500, cors);
    }
  }
};
function json(data, status, headers) {
  return new Response(JSON.stringify(data), { status, headers: { "Content-Type": "application/json; charset=utf-8", ...headers } });
}
