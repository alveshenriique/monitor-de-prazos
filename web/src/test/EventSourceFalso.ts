type Ouvinte = (evento: MessageEvent<string>) => void

/** EventSource controlado pelo teste: abre, cai e emite eventos quando o teste pede. */
export class EventSourceFalso {
  static readonly CONNECTING = 0
  static readonly OPEN = 1
  static readonly CLOSED = 2
  static instancias: EventSourceFalso[] = []

  readonly url: string
  readyState = EventSourceFalso.CONNECTING
  onopen: (() => void) | null = null
  onerror: (() => void) | null = null
  private readonly ouvintes = new Map<string, Ouvinte[]>()

  constructor(url: string) {
    this.url = url
    EventSourceFalso.instancias.push(this)
  }

  static ultima(): EventSourceFalso {
    const ultima = EventSourceFalso.instancias.at(-1)
    if (!ultima) throw new Error('Nenhum EventSource foi aberto.')
    return ultima
  }

  addEventListener(tipo: string, ouvinte: Ouvinte): void {
    this.ouvintes.set(tipo, [...(this.ouvintes.get(tipo) ?? []), ouvinte])
  }

  close(): void {
    this.readyState = EventSourceFalso.CLOSED
  }

  abrir(): void {
    this.readyState = EventSourceFalso.OPEN
    this.onopen?.()
  }

  cair(): void {
    this.readyState = EventSourceFalso.CONNECTING
    this.onerror?.()
  }

  emitir(tipo: string, dados: unknown, id: string): void {
    const evento = new MessageEvent<string>(tipo, { data: JSON.stringify(dados), lastEventId: id })
    for (const ouvinte of this.ouvintes.get(tipo) ?? []) {
      ouvinte(evento)
    }
  }
}
