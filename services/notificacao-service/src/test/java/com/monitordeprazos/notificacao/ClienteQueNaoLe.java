package com.monitordeprazos.notificacao;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Cliente SSE que para de ler o stream logo depois do comentário inicial, como um navegador travado ou uma
 * rede congestionada. O buffer de recepção mínimo faz o servidor sentir a falta de leitura em poucos bytes.
 */
public final class ClienteQueNaoLe implements AutoCloseable {

    private final Socket socket;

    private ClienteQueNaoLe(Socket socket) {
        this.socket = socket;
    }

    public static ClienteQueNaoLe conectar(int porta) throws IOException {
        var socket = new Socket();
        socket.setReceiveBufferSize(1024);
        socket.setSoTimeout(10_000);
        socket.connect(new InetSocketAddress("localhost", porta));
        socket.getOutputStream().write("""
                GET /api/stream/prazos HTTP/1.1\r
                Host: localhost\r
                Accept: text/event-stream\r
                \r
                """.getBytes(StandardCharsets.US_ASCII));
        lerAteOComentarioInicial(socket.getInputStream());
        return new ClienteQueNaoLe(socket);
    }

    private static void lerAteOComentarioInicial(InputStream entrada) throws IOException {
        var lido = new StringBuilder();
        while (!lido.toString().contains(":conectado")) {
            int b = entrada.read();
            if (b < 0) {
                throw new IOException("Conexão encerrada antes do comentário inicial: " + lido);
            }
            lido.append((char) b);
        }
    }

    @Override
    public void close() throws IOException {
        socket.close();
    }
}
