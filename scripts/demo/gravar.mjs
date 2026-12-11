// Grava um roteiro de demonstração do painel em vídeo, com legendas sobrepostas e um cursor visível.
//
// Uso: node gravar.mjs fluxo|resiliencia
//
// Gera em saida/ o vídeo <roteiro>.webm e o arquivo <roteiro>.filtro, com o trecho de filtro do ffmpeg que
// corta o começo em branco e acelera as esperas longas. O scripts/gravar-demo.sh transforma os dois em GIF.
//
// Variáveis opcionais: PAINEL_URL, API_PRAZOS_URL, ENV_FILE.
import { execFileSync } from 'node:child_process'
import { mkdirSync, renameSync, writeFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'
import { chromium } from 'playwright'

const RAIZ = fileURLToPath(new URL('../..', import.meta.url))
const SAIDA = fileURLToPath(new URL('./saida/', import.meta.url))
const PAINEL = process.env.PAINEL_URL ?? 'http://localhost:3000'
const API_PRAZOS = process.env.API_PRAZOS_URL ?? 'http://localhost:8081'
const COMPOSE = [
  'compose',
  '-f',
  `${RAIZ}infra/docker-compose.yml`,
  '--env-file',
  process.env.ENV_FILE ?? `${RAIZ}infra/.env`,
]
const TELA = { width: 1280, height: 720 }
const FUSO = 'America/Sao_Paulo'

// ---------------------------------------------------------------------------------------------------------
// Datas e publicações

function hoje() {
  return new Intl.DateTimeFormat('en-CA', { timeZone: FUSO, dateStyle: 'short' }).format(new Date())
}

function somarDias(data, dias) {
  const d = new Date(`${data}T00:00:00Z`)
  d.setUTCDate(d.getUTCDate() + dias)
  return d.toISOString().slice(0, 10)
}

/** O 18 de dezembro do recesso atual ou do próximo, para o prazo da demonstração atravessar o recesso forense. */
function vesperaDoRecesso() {
  const data = hoje()
  const ano = Number(data.slice(0, 4))
  return data.slice(5) <= '01-20' ? `${ano - 1}-12-18` : `${ano}-12-18`
}

/** Número CNJ com dígito verificador pelo módulo 97 da Resolução CNJ 65/2008. */
function numeroCnj() {
  const sequencial = String(Math.floor(Math.random() * 9_999_999) + 1).padStart(7, '0')
  const ano = hoje().slice(0, 4)
  const origem = String(Math.floor(Math.random() * 9999) + 1).padStart(4, '0')
  const resto = BigInt(`${sequencial}${ano}826${origem}00`) % 97n
  const digito = String(98n - resto).padStart(2, '0')
  return `${sequencial}-${digito}.${ano}.8.26.${origem}`
}

async function registrar(dataDisponibilizacao, prazoEmDias) {
  const resposta = await fetch(`${API_PRAZOS}/api/publicacoes`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Idempotency-Key': crypto.randomUUID() },
    body: JSON.stringify({ numeroProcesso: numeroCnj(), dataDisponibilizacao, prazoEmDias }),
  })
  if (!resposta.ok) throw new Error(`POST /api/publicacoes respondeu ${resposta.status}`)
}

/** Prazos de exemplo, com urgências variadas, para a lista não começar vazia. */
async function semear() {
  const base = hoje()
  for (const [dias, prazo] of [
    [-30, 5],
    [-6, 5],
    [-3, 5],
    [-1, 10],
    [-10, 30],
  ]) {
    await registrar(somarDias(base, dias), prazo)
  }
}

function compose(...argumentos) {
  execFileSync('docker', [...COMPOSE, ...argumentos], { stdio: 'ignore' })
}

// ---------------------------------------------------------------------------------------------------------
// Gravação

/** Cursor desenhado na página, porque o vídeo do Playwright não mostra o ponteiro do sistema. */
function instalarCursor() {
  const desenhar = () => {
    if (document.getElementById('cursor-demo')) return
    const cursor = document.createElement('div')
    cursor.id = 'cursor-demo'
    cursor.innerHTML =
      '<svg width="22" height="22" viewBox="0 0 22 22"><path d="M3 2l15 9-6.5 1.5L8 19z" fill="#161b26" stroke="#fff" stroke-width="1.5" stroke-linejoin="round"/></svg>'
    Object.assign(cursor.style, {
      position: 'fixed',
      top: '0',
      left: '0',
      zIndex: '2147483647',
      pointerEvents: 'none',
      transform: 'translate(-100px, -100px)',
    })
    document.body.append(cursor)
    document.addEventListener(
      'mousemove',
      (evento) => {
        cursor.style.transform = `translate(${evento.clientX - 3}px, ${evento.clientY - 2}px)`
      },
      true,
    )
  }
  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', desenhar)
  } else {
    desenhar()
  }
}

async function legenda(pagina, texto) {
  await pagina.evaluate((conteudo) => {
    let elemento = document.getElementById('legenda-demo')
    if (!elemento) {
      elemento = document.createElement('div')
      elemento.id = 'legenda-demo'
      Object.assign(elemento.style, {
        position: 'fixed',
        left: '28px',
        bottom: '28px',
        zIndex: '2147483646',
        maxWidth: '500px',
        padding: '12px 22px',
        borderRadius: '10px',
        background: 'rgba(22, 27, 38, 0.92)',
        boxShadow: '0 8px 24px rgba(22, 27, 38, 0.25)',
        color: '#ffffff',
        font: "600 20px/1.35 'IBM Plex Sans Variable', system-ui, sans-serif",
        pointerEvents: 'none',
      })
      document.body.append(elemento)
    }
    elemento.textContent = conteudo ?? ''
    elemento.style.display = conteudo ? 'block' : 'none'
  }, texto)
}

async function clicar(pagina, alvo) {
  await alvo.scrollIntoViewIfNeeded()
  const caixa = await alvo.boundingBox()
  if (!caixa) throw new Error('Elemento sem posição na tela')
  await pagina.mouse.move(caixa.x + caixa.width / 2, caixa.y + caixa.height / 2, { steps: 18 })
  await pagina.waitForTimeout(250)
  await pagina.mouse.down()
  await pagina.mouse.up()
}

async function rolar(pagina, distancia, passos = 12) {
  for (let i = 0; i < passos; i++) {
    await pagina.mouse.wheel(0, distancia / passos)
    await pagina.waitForTimeout(40)
  }
}

class Relogio {
  constructor() {
    this.zero = Date.now()
    this.inicio = 0
    this.trechos = []
  }

  agora() {
    return (Date.now() - this.zero) / 1000
  }

  /** Marca o começo útil do vídeo, depois da página carregada. */
  comecar() {
    this.inicio = this.agora()
  }

  /** Executa uma espera longa e marca o trecho para ser acelerado no GIF. */
  async acelerar(velocidade, espera) {
    const inicio = this.agora()
    await espera()
    this.trechos.push({ inicio, fim: this.agora(), velocidade })
  }

  /** Filtro do ffmpeg que corta o começo e acelera os trechos marcados, com a saída em [v]. */
  filtro() {
    const partes = []
    let anterior = this.inicio
    for (const trecho of this.trechos) {
      partes.push({ inicio: anterior, fim: trecho.inicio, velocidade: 1 })
      partes.push(trecho)
      anterior = trecho.fim
    }
    partes.push({ inicio: anterior, fim: null, velocidade: 1 })
    const usadas = partes.filter((parte) => parte.fim === null || parte.fim - parte.inicio > 0.05)
    const rotulos = usadas.map((_, i) => `[s${i}]`)
    const cadeias = usadas.map((parte, i) => {
      const fim = parte.fim === null ? '' : `:end=${parte.fim.toFixed(2)}`
      const pts = parte.velocidade === 1 ? 'PTS-STARTPTS' : `(PTS-STARTPTS)/${parte.velocidade}`
      return `${rotulos[i]}trim=start=${parte.inicio.toFixed(2)}${fim},setpts=${pts}[p${i}]`
    })
    return [
      `[0:v]split=${usadas.length}${rotulos.join('')}`,
      ...cadeias,
      `${usadas.map((_, i) => `[p${i}]`).join('')}concat=n=${usadas.length}:v=1:a=0[v]`,
    ].join(';')
  }
}

const lista = (pagina) => pagina.getByRole('list', { name: 'Prazos em ordem de vencimento' })
const linhas = (pagina) => lista(pagina).getByRole('listitem')

async function esperarLinhas(pagina, quantidade, timeout) {
  await pagina.waitForFunction(
    (minimo) =>
      document.querySelectorAll('ol[aria-labelledby="titulo-da-lista"] > li').length >= minimo,
    quantidade,
    { timeout },
  )
}

async function abrirPainel(pagina, relogio) {
  await pagina.goto(PAINEL)
  await pagina.getByText('Ao vivo', { exact: true }).waitFor()
  await linhas(pagina).first().waitFor()
  await pagina.evaluate(() => document.fonts.ready)
  relogio.comecar()
}

/** Abre o painel, simula uma publicação, vê o prazo chegar ao vivo e abre o calendário dele. */
async function fluxo(pagina, relogio) {
  await abrirPainel(pagina, relogio)
  await legenda(pagina, 'Prazos monitorados, em ordem de vencimento')
  await pagina.waitForTimeout(2200)

  await legenda(pagina, 'Simulando uma intimação publicada no DJe')
  await clicar(pagina, pagina.getByRole('button', { name: 'Simular publicação' }).first())
  const formulario = pagina.getByRole('dialog', { name: 'Simular publicação' })
  await formulario.getByLabel('Número do processo').waitFor()
  await pagina.waitForTimeout(500)
  await clicar(pagina, formulario.getByRole('button', { name: 'Gerar número válido' }))
  await pagina.waitForTimeout(500)
  await formulario.getByLabel('Disponibilização no DJe').fill(vesperaDoRecesso())
  await pagina.waitForTimeout(300)
  const prazo = formulario.getByLabel('Prazo em dias úteis')
  await clicar(pagina, prazo)
  await prazo.selectText()
  await prazo.pressSequentially('5', { delay: 120 })
  await pagina.waitForTimeout(500)
  const numero = await formulario.getByLabel('Número do processo').inputValue()
  const antes = await linhas(pagina).count()
  await clicar(pagina, formulario.getByRole('button', { name: 'Registrar publicação' }))
  await formulario.getByText('Publicação registrada').waitFor()
  await pagina.waitForTimeout(1600)
  await clicar(pagina, formulario.getByRole('button', { name: 'Fechar' }))

  await esperarLinhas(pagina, antes + 1, 30_000)
  await legenda(pagina, 'O prazo calculado chega ao vivo pelo SSE')
  const novo = lista(pagina).getByRole('button', { name: new RegExp(numero.replaceAll('.', '\\.')) })
  await novo.scrollIntoViewIfNeeded()
  const caixa = await novo.boundingBox()
  if (caixa) await pagina.mouse.move(caixa.x + caixa.width - 60, caixa.y + caixa.height / 2, { steps: 20 })
  await pagina.waitForTimeout(2600)

  await legenda(pagina, 'O detalhe mostra a linha do tempo do prazo')
  await clicar(pagina, novo)
  const detalhe = pagina.getByRole('dialog', { name: 'Detalhe do prazo' })
  await detalhe.getByRole('table').first().waitFor()
  await pagina.waitForTimeout(2400)

  await legenda(pagina, 'E o calendário, dia a dia, com o recesso forense')
  const painel = await detalhe.boundingBox()
  if (painel) await pagina.mouse.move(painel.x + painel.width / 2, painel.y + painel.height / 2, { steps: 12 })
  await rolar(pagina, 420, 16)
  await pagina.waitForTimeout(1200)
  await rolar(pagina, 400, 16)
  await pagina.waitForTimeout(3600)
}

/** Derruba o Kafka, registra três publicações, religa o Kafka e vê os três prazos chegarem. */
async function resiliencia(pagina, relogio) {
  await abrirPainel(pagina, relogio)
  await legenda(pagina, 'Painel ao vivo, com o Kafka no ar')
  await pagina.waitForTimeout(2200)

  await legenda(pagina, 'Parando o contêiner do Kafka')
  await relogio.acelerar(4, async () => {
    compose('stop', 'kafka')
  })
  await legenda(pagina, 'Kafka fora do ar')
  await pagina.waitForTimeout(1800)

  await clicar(pagina, pagina.getByRole('button', { name: 'Simular publicação' }).first())
  const formulario = pagina.getByRole('dialog', { name: 'Simular publicação' })
  const prazo = formulario.getByLabel('Prazo em dias úteis')
  await prazo.waitFor()
  await prazo.fill('5')
  const antes = await linhas(pagina).count()
  for (let i = 1; i <= 3; i++) {
    await clicar(pagina, formulario.getByRole('button', { name: 'Gerar número válido' }))
    await pagina.waitForTimeout(300)
    await clicar(pagina, formulario.getByRole('button', { name: 'Registrar publicação' }))
    await formulario.getByText('Publicação registrada').waitFor()
    await legenda(pagina, `${i} de 3 publicações registradas na outbox`)
    await pagina.waitForTimeout(900)
  }
  await legenda(pagina, '3 publicações registradas na outbox')
  await pagina.waitForTimeout(1200)
  await clicar(pagina, formulario.getByRole('button', { name: 'Fechar' }))

  await legenda(pagina, 'Nada chega: os eventos esperam na outbox')
  await pagina.waitForTimeout(3500)
  if ((await linhas(pagina).count()) !== antes) {
    throw new Error('Um prazo chegou com o Kafka fora do ar')
  }

  await legenda(pagina, 'Religando o Kafka, trecho acelerado')
  await relogio.acelerar(4, async () => {
    compose('start', 'kafka')
    await esperarLinhas(pagina, antes + 3, 180_000)
  })
  await legenda(pagina, 'Kafka de volta: nenhum evento perdido')
  await lista(pagina)
    .getByRole('listitem')
    .filter({ hasText: 'Novo' })
    .nth(1)
    .evaluate((item) => item.scrollIntoView({ block: 'center', behavior: 'smooth' }))
  await pagina.waitForTimeout(5000)
}

const ROTEIROS = { fluxo, resiliencia }

async function gravar(nome) {
  const roteiro = ROTEIROS[nome]
  if (!roteiro) throw new Error(`Roteiro desconhecido: ${nome}. Use fluxo ou resiliencia.`)
  mkdirSync(SAIDA, { recursive: true })
  if (nome === 'fluxo') await semear()

  const navegador = await chromium.launch()
  const contexto = await navegador.newContext({
    viewport: TELA,
    locale: 'pt-BR',
    timezoneId: FUSO,
    recordVideo: { dir: SAIDA, size: TELA },
  })
  await contexto.addInitScript(instalarCursor)
  const pagina = await contexto.newPage()
  const relogio = new Relogio()
  try {
    await roteiro(pagina, relogio)
  } finally {
    await contexto.close()
    await navegador.close()
  }
  const video = await pagina.video()?.path()
  if (!video) throw new Error('O Playwright não gerou o vídeo')
  renameSync(video, `${SAIDA}${nome}.webm`)
  writeFileSync(`${SAIDA}${nome}.filtro`, relogio.filtro())
  console.log(`${nome}: ${relogio.agora().toFixed(1)} s gravados, ${relogio.trechos.length} trecho(s) acelerado(s)`)
}

await gravar(process.argv[2])
