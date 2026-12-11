# DroidBoost Web — Otimizador Android 1-Clique via WebADB

Otimizador Android 100% local no navegador usando **WebUSB + WebADB** (`@yume-chan/adb`), sem precisar instalar nada no computador e sem root no celular.

## Recursos

- **Detecção automática da fabricante:** Samsung (One UI), Xiaomi/Redmi/POCO (MIUI/HyperOS), Motorola, Realme/OPPO/OnePlus e Android puro/Google.
- **Trava anti-bootloop:** pacotes vitais do sistema (`systemui`, launchers, telefonia, Google Play Services, teclado, configurações) nunca são removidos.
- **Backup automático + "Restaurar Tudo":** salva a lista de pacotes ativos antes de otimizar e permite reverter pacotes e configurações com 1 clique.
- **Otimização em 1 clique (`Seguro`, `Turbo` ou `Personalizado`):**
  - Debloat seguro por marca (telemetria, anúncios da fabricante, parceiros, GOS/AR).
  - Animações em `0.5x` e desativação de desfoques pesados de janela.
  - Restrição de 2º plano (`RUN_IN_BACKGROUND ignore`) apenas em apps pesados de lojas/redes/streaming (protegendo WhatsApp, e-mail, bancos, governo e autenticadores).
  - Compilação AOT (`speed-profile` nos apps principais e `speed` na câmera nativa).
- **Limpeza de Espaço:** identifica os maiores apps e jogos desativados ocupando armazenamento.
- **Modo Demonstração:** teste a interface completa sem precisar conectar um aparelho.

## Requisitos

- Navegador baseado em Chromium no computador (**Google Chrome**, **Brave**, **Microsoft Edge** ou **Opera**).
- **Depuração USB** ativada nas *Opções do desenvolvedor* do Android.
- **HTTPS** em produção (ou `http://localhost` localmente) — exigência de segurança do WebUSB.

> **Dica:** se você já usa `adb` no terminal do PC, execute `adb kill-server` antes de conectar pelo navegador para liberar a porta USB.

## Rodar localmente

```bash
npm install
npm run dev
```

Acesse `http://localhost:5173`.

## Deploy gratuito

- **GitHub Pages:** basta fazer push na branch `main` e ativar **Settings → Pages → Source: GitHub Actions**.
- **Cloudflare Pages / Vercel / Netlify:** conecte este repositório com comando de build `npm run build` e diretório de saída `dist`.
