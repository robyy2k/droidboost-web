# DroidBoost — Otimizador Android 1-Clique (WebADB + APK)

[English version](README.en.md)

Otimizador Android 100% local no navegador usando **WebUSB + WebADB** (`@yume-chan/adb`), sem precisar instalar nada no computador e sem root no celular.

## Recursos

- **Detecção automática da fabricante:** Samsung (One UI), Xiaomi/Redmi/POCO (MIUI/HyperOS), Motorola, Realme/OPPO/OnePlus e Android puro/Google.
- **Trava anti-bootloop:** pacotes vitais do sistema (`systemui`, launchers, telefonia, Google Play Services, teclado, configurações) nunca são removidos.
- **Backup automático + "Restaurar Tudo":** salva a lista de pacotes ativos antes de otimizar e permite reverter pacotes e configurações com 1 clique.
- **Landing page + site bilíngue PT/EN** (toggle persistido), com antes/depois, mockups do APK, FAQ e botão de download do APK em destaque.
- **Prévia ("só analisar"):** antes de otimizar, revisão item a item do que seria removido/desativado/restringido, com motivo, risco por app e checkboxes — só executa após confirmação e respeita desmarcados. No Turbo (e quando há itens de risco), exige ciência explícita.
- **Perfis por uso:** `Jogar` (debloat Turbo + animações 0.5x + AOT ligado, sem restringir jogos/mídia), `Bateria` (debloat Seguro + mais restrição de 2º plano + animações 0.5x), `Equilibrado` (= `Seguro`), além de `Turbo` e `Personalizado`.
- **Histórico de otimizações** em `localStorage` (data/hora, perfil, removidos, restringidos, cache liberado, espaço ganho) com botão limpar.
- **Arquivos grandes no `/sdcard`:** maiores arquivos/pastas em Downloads, DCIM, Pictures, Movies, Documents e mídia do WhatsApp (timeout + top 50), seleção explícita, confirmação destrutiva listando itens e log com espaço liberado. Nunca pastas de sistema.
- **Bateria:** ranking estimado por app via `dumpsys batterystats` e restrição de 2º plano dos piores, respeitando protegidos/vitais.
- **Agendamento (APK):** limpeza semanal automática de cache (domingo ~10h) com notificação; na web há apenas a nota visual.
- **Otimização em 1 clique (`Equilibrado`/`Seguro`, `Jogar`, `Bateria`, `Turbo` ou `Personalizado`):**
  - Debloat seguro por marca (telemetria, anúncios da fabricante, parceiros, GOS/AR).
  - Animações em `0.5x` e desativação de desfoques pesados de janela.
  - Restrição de 2º plano (`RUN_IN_BACKGROUND ignore`) apenas em apps pesados de lojas/redes/streaming (protegendo WhatsApp, e-mail, bancos, governo e autenticadores).
  - Compilação AOT (`speed-profile` nos apps principais e `speed` na câmera nativa).
  - Limpeza de cache de todos os apps (`pm trim-caches`), sem apagar dados nem login, com o espaço liberado no relatório final.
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

## 📱 Versão APK (sem PC) — DroidBoost para Android

Para quem não tem computador: o mesmo otimizador roda **no próprio celular**
pelo app Android em [`android/`](android/), usando o
[Shizuku](https://github.com/RikkaApps/Shizuku) (grátis, sem root) para obter
a permissão de shell que a versão web obtém via WebADB.

**Como usar:**

1. Baixe o APK: na [release mais recente](https://github.com/robyy2k/droidboost-web/releases)
   (arquivo `droidboost.apk`) ou no artifact **droidboost-apk** do workflow
   *Build DroidBoost APK* em Actions. Instale (permita "instalar apps
   desconhecidos" para o navegador/gerenciador de arquivos).
2. Instale o **Shizuku** pela Play Store.
3. Ative o Shizuku **sem PC** (Android 11+): Configurações → Opções do
   desenvolvedor → **Depuração sem fio** → no Shizuku, "Iniciar via depuração
   sem fio" → pareie com o código exibido em "Parear dispositivo com código"
   → toque em **Iniciar** no Shizuku.
4. Abra o **DroidBoost**, toque em "Pedir permissão ao Shizuku", autorize,
   escolha um perfil (**Equilibrado**, **Jogar**, **Bateria**, **Seguro** ou
   **Turbo** — regras descritas na tela), revise a **prévia** item a item
   (descrição/motivo, badge de risco e checkboxes; no Turbo/Jogar e quando há
   item de risco selecionado, a ciência dos riscos é obrigatória) e confirme.
   Backup automático e **Restaurar tudo** inclusos.

**Recursos do APK (v1.4.0):** interface premium com navegação inferior (Início, Otimizar, Limpeza e Registro), cards arredondados e hero com otimização em 1 toque; os mesmos perfis/prévia/risco por app da web, os mesmos perfis/prévia/risco por app da web,
**histórico** de otimizações em arquivo interno (data/hora, perfil, removidos,
restringidos, cache liberado e espaço ganho, com botão limpar), **arquivos
grandes** no `/sdcard` (só Download/DCIM/Pictures/Movies/Documents e mídia do
WhatsApp, seleção explícita + confirmação destrutiva, nunca sistema),
**bateria por app** (ranking estimado via `dumpsys batterystats`, rotulado como
estimativa, com restrição dos piores respeitando protegidos/vitais),
**limpeza semanal de cache** agendada (domingo ~10h, AlarmManager, notificação
de conclusão com o espaço liberado; exige o Shizuku ativo na hora — se não
estiver, avisa por notificação e tenta na semana seguinte), painel **Dados do
celular**, **Limpeza de Espaço** (maiores apps) e interface **bilíngue PT/EN**
seguindo o idioma do sistema.

**Limitações:**

- Pareamento sem fio exige **Android 11+**; em versões antigas, o Shizuku só
  ativa com PC (ADB) ou root.
- Ao **reiniciar o celular**, o Shizuku para: abra o app dele e toque em
  "Iniciar" de novo (o pareamento fica salvo). A limpeza semanal agendada
  depende disso: sem Shizuku ativo no domingo ~10h, ela só avisa e reagenda.
- O ranking de bateria é uma **estimativa** do `dumpsys batterystats` desde a
  última carga, não uma medição exata; sem uso após carregar, pode vir vazio.
- O APK é assinado com chave de release própria e estável (instalar por cima
  funciona enquanto a assinatura for a mesma; se trocar, desinstale antes).
- A base de dados (debloat por marca, trava anti-bootloop, protegidos) é a
  mesma da versão web: `android/.../DebloatData.kt` é gerado de
  `src/data/debloatDb.ts` por `android/tools/generate_data.py`.

> **Play Protect:** como o APK é distribuído fora da Play Store e usa o Shizuku
> para executar comandos de otimização, o Play Protect pode mostrar um aviso na
> instalação. Toque em **Mais detalhes → Instalar mesmo assim**. O código-fonte
> é aberto neste repositório e o APK é assinado com chave de release própria e
> estável (a partir da v1.0.1; quem instalou a v1.0.0 precisa desinstalar antes
> de atualizar, pois a assinatura mudou).
