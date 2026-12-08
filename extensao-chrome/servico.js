// Manda ao programa Bater ponto (no próprio PC) o endereço da aba ativa.
// Manda vazio quando o Chrome não está em primeiro plano. Não guarda nem envia
// nada para fora do PC.
const ENDERECO = "http://127.0.0.1:47823/aba";

async function enviar() {
  let url = "";
  try {
    const janela = await chrome.windows.getLastFocused();
    if (janela && janela.focused) {
      const [aba] = await chrome.tabs.query({ active: true, windowId: janela.id });
      url = (aba && aba.url) || "";
    }
  } catch (e) {}
  try {
    await fetch(ENDERECO, {
      method: "POST",
      headers: { "X-Bater-Ponto": "1", "Content-Type": "text/plain" },
      body: url,
    });
  } catch (e) {
    // Programa fechado: tudo bem, tenta de novo no próximo evento.
  }
}

chrome.tabs.onActivated.addListener(enviar);
chrome.tabs.onUpdated.addListener((id, mudanca) => {
  if (mudanca.url || mudanca.status === "complete") enviar();
});
chrome.windows.onFocusChanged.addListener(enviar);
chrome.windows.onRemoved.addListener(enviar);
chrome.runtime.onStartup.addListener(enviar);
chrome.runtime.onInstalled.addListener(enviar);

// Sinal de vida a cada 30 s, para o programa saber que a extensão está ligada.
chrome.alarms.create("pulso", { periodInMinutes: 0.5 });
chrome.alarms.onAlarm.addListener(enviar);
