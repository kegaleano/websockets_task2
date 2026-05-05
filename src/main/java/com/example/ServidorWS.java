package com.example;
import java.io.PrintStream;
import java.util.Map;
import javax.websocket.CloseReason;
import javax.websocket.OnClose;
import javax.websocket.OnError;
import javax.websocket.OnMessage;
import javax.websocket.OnOpen;
import javax.websocket.Session;
import javax.websocket.server.ServerEndpoint;
import org.glassfish.tyrus.server.Server;

@ServerEndpoint("/primos")
public class ServidorWS {
    private volatile Session sesionCliente;
    private volatile boolean calculoEnCurso = false;

    public ServidorWS() {
    }

    @OnOpen
    public void onOpen(Session sesion) {
        this.sesionCliente = sesion;
        System.out.println("[Servidor] Cliente conectado: " + sesion.getId());
        this.enviarMensaje(sesion, "{\"info\": \"Servidor listo. Envía INICIAR:<N>\"}");
    }

    @OnMessage
    public void onMessage(String mensaje, Session sesion) {
        System.out.println("[Servidor] Comando recibido: " + mensaje);
        if (!mensaje.startsWith("INICIAR:")) {
            this.enviarMensaje(sesion, "{\"error\": \"Comando desconocido. Usa INICIAR:<N>\"}");
        } else if (this.calculoEnCurso) {
            this.enviarMensaje(sesion, "{\"error\": \"Ya hay un cálculo en curso. Espera a que termine.\"}");
        } else {
            try {
                int n = Integer.parseInt(mensaje.split(":")[1].trim());
                if (n < 2 || n > 1000) {
                    this.enviarMensaje(sesion, "{\"error\": \"N debe estar entre 2 y 1000.\"}");
                    return;
                }

                Thread hiloCalculo = new Thread(() -> this.ejecutarCriba(n, sesion));
                hiloCalculo.setDaemon(true);
                hiloCalculo.setName("hilo-criba-" + n);
                hiloCalculo.start();
            } catch (NumberFormatException var5) {
                this.enviarMensaje(sesion, "{\"error\": \"Formato inválido. Usa INICIAR:<número entero>\"}");
            }

        }
    }

    @OnClose
    public void onClose(Session sesion, CloseReason razon) {
        System.out.println("[Servidor] Cliente desconectado: " + razon.getReasonPhrase());
        this.sesionCliente = null;
    }

    @OnError
    public void onError(Session sesion, Throwable error) {
        PrintStream var10000 = System.err;
        String var10001 = sesion.getId();
        var10000.println("[Servidor] Error en sesión " + var10001 + ": " + error.getMessage());
    }

    private void ejecutarCriba(int n, Session sesion) {
        this.calculoEnCurso = true;
        int total = n - 1;
        System.out.println("[Servidor] Iniciando criba para N=" + n + " (" + total + " números)");

        try {
            for(int numero = 2; numero <= n; ++numero) {
                if (!sesion.isOpen()) {
                    System.out.println("[Servidor] Cliente desconectado. Abortando cálculo.");
                    return;
                }

                boolean primo = this.esPrimo(numero);
                int procesados = numero - 1;
                Thread.sleep(150L);
                String resultado = primo ? numero + " es primo" : numero + " no es primo";
                String json = String.format("{\"processed\": %d, \"total\": %d, \"result\": \"%s\"}", procesados, total, resultado);
                this.enviarMensaje(sesion, json);
            }

            String jsonFinal = String.format("{\"status\": \"DONE\", \"processed\": %d, \"total\": %d}", total, total);
            this.enviarMensaje(sesion, jsonFinal);
            System.out.println("[Servidor] Cálculo completado para N=" + n);
        } catch (InterruptedException var12) {
            Thread.currentThread().interrupt();
            System.out.println("[Servidor] Hilo de cálculo interrumpido.");
        } finally {
            this.calculoEnCurso = false;
        }
    }

    private boolean esPrimo(int n) {
        if (n < 2) {
            return false;
        } else if (n == 2) {
            return true;
        } else if (n % 2 == 0) {
            return false;
        } else {
            for(int i = 3; (long)i * (long)i <= (long)n; i += 2) {
                if (n % i == 0) {
                    return false;
                }
            }

            return true;
        }
    }

    private synchronized void enviarMensaje(Session sesion, String json) {
        try {
            if (sesion != null && sesion.isOpen()) {
                sesion.getBasicRemote().sendText(json);
            }
        } catch (Exception e) {
            System.err.println("[Servidor] Error al enviar mensaje: " + e.getMessage());
        }

    }

    public static void main(String[] args) throws Exception {
        Server servidor = new Server("localhost", 8025, "/ws", (Map)null, new Class[]{ServidorWS.class});

        try {
            servidor.start();
            System.out.println("╔══════════════════════════════════════════╗");
            System.out.println("║  Servidor WebSocket iniciado             ║");
            System.out.println("║  ws://localhost:8025/ws/primos           ║");
            System.out.println("║  Presiona ENTER para detener             ║");
            System.out.println("╚══════════════════════════════════════════╝");
            System.in.read();
        } finally {
            servidor.stop();
            System.out.println("[Servidor] Detenido.");
        }

    }
}
